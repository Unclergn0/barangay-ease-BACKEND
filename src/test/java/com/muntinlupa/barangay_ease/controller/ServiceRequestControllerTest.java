package com.muntinlupa.barangay_ease.controller;

import com.muntinlupa.barangay_ease.model.Resident;
import com.muntinlupa.barangay_ease.model.ServiceRequest;
import com.muntinlupa.barangay_ease.repository.ResidentRepository;
import com.muntinlupa.barangay_ease.repository.ServiceRequestFileRepository;
import com.muntinlupa.barangay_ease.repository.ServiceRequestRepository;
import com.muntinlupa.barangay_ease.security.AppUser;
import com.muntinlupa.barangay_ease.service.FileStorageService;
import com.muntinlupa.barangay_ease.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceRequestControllerTest {

    @Mock private ServiceRequestRepository requests;
    @Mock private ResidentRepository residents;
    @Mock private ServiceRequestFileRepository files;
    @Mock private FileStorageService storage;
    @Mock private NotificationService notifications;

    @InjectMocks private ServiceRequestController controller;

    @BeforeEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void cleanupSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticate(Long id, String role, Integer barangayId) {
        AppUser principal = new AppUser(id, "test@example.com", role, "Test Barangay", barangayId);
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void adminListUsesRequestBarangayQuery() {
        authenticate(10L, "ADMIN", 2);
        when(requests.findVisibleToBarangay(2)).thenReturn(List.of(new ServiceRequest()));

        ResponseEntity<?> response = controller.all();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(requests).findVisibleToBarangay(2);
        verify(requests, never()).findByResident_BarangayId(anyInt());
    }

    @Test
    void nonAdminCannotListAdminRequests() {
        authenticate(4L, "RESIDENT", 2);

        ResponseEntity<?> response = controller.all();

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verifyNoInteractions(requests);
    }

    @Test
    void adminFromAnotherBarangayCannotUpdateRequest() {
        authenticate(11L, "ADMIN", 3);
        Resident owner = resident(4, 2);
        ServiceRequest request = request(owner, 2, "Pending");
        when(requests.findById(99)).thenReturn(Optional.of(request));

        ResponseEntity<?> response = controller.status(99, "Approved", null);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Pending", request.getStatus());
        verify(requests, never()).save(any());
        verifyNoInteractions(notifications);
    }

    @Test
    void adminCanUpdateRequestWithinRecordedBarangay() {
        authenticate(11L, "ADMIN", 2);
        ServiceRequest request = request(resident(4, 3), 2, "Pending");
        when(requests.findById(99)).thenReturn(Optional.of(request));
        when(requests.save(request)).thenReturn(request);

        ResponseEntity<?> response = controller.status(99, "Approved", "Ready for processing");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Approved", request.getStatus());
        verify(requests).save(request);
        verify(notifications).requestStatusChanged(request, "Approved", "Ready for processing");
    }

    @Test
    void residentCanSubmitRequestWithSupportingFile() throws Exception {
        authenticate(4L, "RESIDENT", 2);
        Resident resident = resident(4, 2);
        when(residents.findById(4)).thenReturn(Optional.of(resident));
        when(requests.save(any(ServiceRequest.class))).thenAnswer(invocation -> {
            ServiceRequest saved = invocation.getArgument(0);
            saved.setRequestId(123);
            return saved;
        });
        when(storage.save(any(), eq("service-requests"))).thenReturn("service-requests/test.pdf");
        when(requests.findById(123)).thenAnswer(invocation -> {
            // The controller refetches after saving file metadata.
            return Optional.empty();
        });

        MockMultipartFile pdf = new MockMultipartFile(
                "files", "proof.pdf", "application/pdf", "%PDF-1.7 test".getBytes());
        LocalDate pickup = nextWeekday();
        LocalTime time = LocalTime.of(10, 0);

        ResponseEntity<?> response = controller.create(
                null, "Barangay Clearance", "Proof of residence", pickup.toString(), time.toString(), List.of(pdf));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertInstanceOf(ServiceRequest.class, response.getBody());
        ServiceRequest saved = (ServiceRequest) response.getBody();
        assertEquals(2, saved.getBarangayId());
        assertEquals(4, saved.getResident().getResidentId());
        verify(files).save(argThat(file ->
                "service-requests/test.pdf".equals(file.getFilePath())
                        && "proof.pdf".equals(file.getFileName())));
        verify(notifications).requestReceived(any(ServiceRequest.class));
    }

    @Test
    void residentCannotSubmitRequestWithoutSupportingFile() {
        authenticate(4L, "RESIDENT", 2);
        when(residents.findById(4)).thenReturn(Optional.of(resident(4, 2)));

        ResponseEntity<?> response = controller.create(
                null, "Barangay Clearance", "Proof of residence", nextWeekday().toString(),
                "10:00", List.of());

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(requests, never()).save(any());
        verifyNoInteractions(storage, files, notifications);
    }

    @Test
    void residentCannotViewAnotherResidentsTransactions() {
        authenticate(4L, "RESIDENT", 2);
        when(requests.findByResident_ResidentIdOrderByCreatedAtDesc(4)).thenReturn(List.of());

        ResponseEntity<?> response = controller.transactions(999);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(requests).findByResident_ResidentIdOrderByCreatedAtDesc(4);
        verify(requests, never()).findByResident_ResidentIdOrderByCreatedAtDesc(999);
    }

    private static Resident resident(Integer id, Integer barangayId) {
        Resident resident = new Resident();
        resident.setResidentId(id);
        resident.setBarangayId(barangayId);
        return resident;
    }

    private static ServiceRequest request(Resident resident, Integer barangayId, String status) {
        ServiceRequest request = new ServiceRequest();
        request.setRequestId(99);
        request.setResident(resident);
        request.setBarangayId(barangayId);
        request.setStatus(status);
        request.setRequestType("Barangay Clearance");
        request.setPurpose("Test purpose");
        return request;
    }

    private static LocalDate nextWeekday() {
        LocalDate date = LocalDate.now(ZoneIdHolder.MANILA).plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private static final class ZoneIdHolder {
        private static final java.time.ZoneId MANILA = java.time.ZoneId.of("Asia/Manila");
    }
}
