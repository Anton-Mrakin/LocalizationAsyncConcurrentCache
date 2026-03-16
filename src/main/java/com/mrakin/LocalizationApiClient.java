package com.mrakin;

import java.util.List;
import java.util.Locale;
import java.util.Map;

interface LocalizationApiClient {
    Map<Integer, String> get(List<Integer> ids, Locale locale);
}