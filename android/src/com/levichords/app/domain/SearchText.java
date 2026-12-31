package com.levichords.app.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SearchText {
    private static final Pattern ACCENTS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private SearchText() {
    }

    static String simplify(String text) {
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        return ACCENTS.matcher(decomposed).replaceAll("").toLowerCase(Locale.US);
    }

    static boolean matches(String simplifiedText, String query) {
        for (String term : SPACES.split(simplify(query))) {
            if (!simplifiedText.contains(term)) {
                return false;
            }
        }
        return true;
    }
}
