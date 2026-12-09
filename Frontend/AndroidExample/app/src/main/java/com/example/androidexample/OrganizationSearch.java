package com.example.androidexample;

import java.util.Locale;

final class OrganizationSearch {
    private static String normalize(String text) { return text == null ? "" : text.trim().toLowerCase(Locale.ROOT); }
    static boolean matches(String name, String query) { return normalize(name).contains(normalize(query)); }
    static int compareNames(String left, String right, boolean descending) {
        int result = normalize(left).compareTo(normalize(right));
        return descending ? -result : result;
    }
    private OrganizationSearch() { }
}
