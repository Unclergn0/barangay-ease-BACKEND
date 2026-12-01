package com.muntinlupa.barangay_ease.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void leavesOriginalMessageUnaffectedAndHandlesNull() {
        String original = "ano ang offce hours nyo?";
        ChatService.normalizeIntentMessage(original);
        assertEquals("ano ang offce hours nyo?", original);
        assertEquals("", ChatService.normalizeIntentMessage(null));
    }
}
