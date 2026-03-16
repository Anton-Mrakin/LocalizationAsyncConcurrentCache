package com.mrakin;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

public class Localization {
    private final ExecutorService threadPool = Executors.newFixedThreadPool(10);
    private final LocalizationApiClient apiClient;
    private final AtomicReference<Map<Locale, Map<Integer, String>>> cache = new AtomicReference<>();
    private final AtomicBoolean isRefreshing = new AtomicBoolean(false);

    public Localization(LocalizationApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Returns localized value for given id and locale.
     */
    public String get(int id, Locale locale) {
        Map<Locale, Map<Integer, String>> localCache = cache.get();
        if (localCache != null) {
            Map<Integer, String> localeMap = localCache.get(locale);
            if (localeMap != null) {
                return localeMap.get(id);
            }
        }
        return null;
    }

    /**
     * Refreshes cache for given ids and locales.
     * First time called strictly before first get, and then may be called periodically.
     * Periodic calls may in theory overlap with each other.
     */
    public void refresh(List<Integer> ids, List<Locale> locales) {
        if (!isRefreshing.compareAndSet(false, true)) {
            return;
        }
        try {
            List<CompletableFuture<Map.Entry<Locale, Map<Integer, String>>>> futures = 
                    locales.stream()
                    .map(locale -> CompletableFuture.supplyAsync(() -> {
                        Map<Integer, String> res = apiClient.get(ids, locale);
                        return (res != null) ? Map.entry(locale, res) : null;
                    }, threadPool))
                    .toList();

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

            Map<Locale, Map<Integer, String>> newCache = futures.stream()
                    .map(CompletableFuture::join)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(
                            Map.Entry::getKey, 
                            Map.Entry::getValue));

            cache.set(newCache);
        } finally {
            isRefreshing.set(false);
        }
    }
}