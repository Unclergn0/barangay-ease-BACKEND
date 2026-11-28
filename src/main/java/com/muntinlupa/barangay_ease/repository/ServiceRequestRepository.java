package com.muntinlupa.barangay_ease.repository;

import com.muntinlupa.barangay_ease.model.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Integer> {
    List<ServiceRequest> findByResident_ResidentId(Integer residentId);
    List<ServiceRequest> findByResident_ResidentIdOrderByCreatedAtDesc(Integer residentId);

    @Query("select count(r) from ServiceRequest r where r.resident.residentId = :residentId and lower(r.requestType) = lower(:requestType) and lower(r.status) in ('pending', 'in review', 'under review')")
    long countActiveRequests(@Param("residentId") Integer residentId, @Param("requestType") String requestType);
    List<ServiceRequest> findByResident_BarangayId(Integer barangayId);
    List<ServiceRequest> findByBarangayId(Integer barangayId);

    /** Uses the request's recorded barangay; falls back to its resident only for legacy rows. */
    @Query("select r from ServiceRequest r where coalesce(r.barangayId, r.resident.barangayId) = :barangayId order by r.createdAt desc")
    List<ServiceRequest> findVisibleToBarangay(@Param("barangayId") Integer barangayId);
}
