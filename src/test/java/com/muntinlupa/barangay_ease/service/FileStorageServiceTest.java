package com.muntinlupa.barangay_ease.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileStorageServiceTest {

    @Test
    void acceptsSupabaseHttpsProjectOrigin() {
        assertEquals("https://project.supabase.co",
                FileStorageService.validateSupabaseUrl("https://project.supabase.co"));
    }

    @Test
    void removesTrailingSlashFromProjectOrigin() {
        assertEquals("https://project.supabase.co",
                FileStorageService.validateSupabaseUrl(" https://project.supabase.co/// "));
    }

    @Test
    void acceptsLocalHttpForDevelopment() {
        assertEquals("http://localhost:54321",
                FileStorageService.validateSupabaseUrl("http://localhost:54321"));
    }

    @Test
    void rejectsMissingUrl() {
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl(" "));
    }

    @Test
    void rejectsUrlWithoutScheme() {
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl("project.supabase.co"));
    }

    @Test
    void rejectsNonHttpsRemoteUrl() {
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl("http://project.supabase.co"));
    }

    @Test
    void rejectsRestApiPathInsteadOfProjectOrigin() {
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl("https://project.supabase.co/rest/v1"));
    }

    @Test
    void rejectsFtpScheme() {
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl("ftp://project.supabase.co"));
    }

    @Test
    void rejectsCredentialsQueryAndFragment() {
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl("https://user:pass@project.supabase.co"));
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl("https://project.supabase.co?key=value"));
        assertThrows(IllegalStateException.class,
                () -> FileStorageService.validateSupabaseUrl("https://project.supabase.co#fragment"));
    }
}
