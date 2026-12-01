package com.muntinlupa.barangay_ease.ai;

import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatServiceNormalizationTest {

    @Test
    void normalizesOfficeHoursTyposAndShortcuts() {
        assertEquals("ano ang office hours nyo", ChatService.normalizeIntentMessage("ano ang offce hrs nyo?"));
        assertEquals("office hours", ChatService.normalizeIntentMessage("ofc hrs"));
        assertEquals("what time open", ChatService.normalizeIntentMessage("what time are u open?"));
    }

    @Test
    void normalizesServiceNamesAndRequirementsTypos() {
        assertEquals("magkano barangay clearance", ChatService.normalizeIntentMessage("magkno brgy clearence"));
        assertEquals("ano requirements sa indigency", ChatService.normalizeIntentMessage("anu reqs sa indgency"));
        assertEquals("residency certificate", ChatService.normalizeIntentMessage("residense certifcate"));
    }

    @Test
    void normalizesCasualFilipinoAndScheduleWords() {
        assertEquals("pwede walk in tomorrow", ChatService.normalizeIntentMessage("pede walkin tom"));
        assertEquals("gaano katagal processing", ChatService.normalizeIntentMessage("gaano katgal procesing"));
    }

    @Test
    void detectsOfficeHoursQuestionsWithTyposAndInformalPhrasing() {
        assertTrue(ChatService.isOfficeHoursQuestion(ChatService.normalizeIntentMessage("ano ang offce hours nyo?")));
        assertTrue(ChatService.isOfficeHoursQuestion(ChatService.normalizeIntentMessage("ofc hrs bukas ba")));
        assertTrue(ChatService.isOfficeHoursQuestion(ChatService.normalizeIntentMessage("what time are you open")));
        assertTrue(ChatService.isOfficeHoursQuestion(ChatService.normalizeIntentMessage("working days and schedule")));
    }

    @Test
    void allBarangayProfilesHaveWeekdayOfficeHoursConfigured() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("knowledge/barangay-knowledge.json")) {
            assertTrue(stream != null, "knowledge database should be available on the test classpath");
            JsonNode profiles = mapper.readTree(stream).path("barangay_profiles");
            assertEquals(9, profiles.size());
            for (JsonNode profile : profiles) {
                assertEquals("8:00 AM - 5:00 PM", profile.path("office_hours").path("weekdays").asText(),
                        "weekday hours should be configured for " + profile.path("name").asText());
            }
        }
    }

    @Test
    void leavesOriginalMessageUnaffectedAndHandlesNull() {
        String original = "ano ang offce hours nyo?";
        ChatService.normalizeIntentMessage(original);
        assertEquals("ano ang offce hours nyo?", original);
        assertEquals("", ChatService.normalizeIntentMessage(null));
    }
}
