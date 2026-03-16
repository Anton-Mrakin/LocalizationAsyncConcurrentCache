package com.mrakin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

public class LocalizationTest {

    @Mock
    private LocalizationApiClient apiClient;

    private Localization localization;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        localization = new Localization(apiClient);
    }

    @Test
    public void testRefreshAndGet() {
        List<Integer> ids = List.of(1, 2);
        List<Locale> locales = List.of(Locale.ENGLISH, Locale.FRANCE);

        Map<Integer, String> enResults = Map.of(1, "one", 2, "two");
        Map<Integer, String> frResults = Map.of(1, "un", 2, "deux");

        when(apiClient.get(eq(ids), eq(Locale.ENGLISH))).thenReturn(enResults);
        when(apiClient.get(eq(ids), eq(Locale.FRANCE))).thenReturn(frResults);

        localization.refresh(ids, locales);

        assertEquals("one", localization.get(1, Locale.ENGLISH));
        assertEquals("two", localization.get(2, Locale.ENGLISH));
        assertEquals("un", localization.get(1, Locale.FRANCE));
        assertEquals("deux", localization.get(2, Locale.FRANCE));
    }

    @Test
    public void testConcurrentRefresh() throws InterruptedException {
        List<Integer> ids = List.of(1);
        List<Locale> locales = List.of(Locale.ENGLISH);

        when(apiClient.get(any(), any())).thenAnswer(invocation -> {
            Thread.sleep(100);
            return Map.of(1, "one");
        });

        Thread t1 = new Thread(() -> localization.refresh(ids, locales));
        Thread t2 = new Thread(() -> localization.refresh(ids, locales));

        t1.start();
        Thread.sleep(20); // ensure t1 starts first and takes lock
        t2.start();

        t1.join();
        t2.join();

        assertEquals("one", localization.get(1, Locale.ENGLISH));
    }
}
