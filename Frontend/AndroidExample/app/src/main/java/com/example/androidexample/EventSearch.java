package com.example.androidexample;

import java.util.Locale;

/** Matching rules for homepage search and category filtering. */
final class EventSearch {
    private EventSearch() { }

    static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    static boolean matches(String name, String location, String category,
                           String query, String selectedCategory) {
        String search = normalize(query);
        String filter = normalize(selectedCategory);
        return (filter.isEmpty() || normalize(category).equals(filter))
                && (search.isEmpty() || normalize(name).contains(search)
                || normalize(location).contains(search));
    }
}
