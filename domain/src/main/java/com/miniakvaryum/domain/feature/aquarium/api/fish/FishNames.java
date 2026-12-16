package com.miniakvaryum.domain.feature.aquarium.api.fish;

/**
 * The rules for a name a child gives a fish (D-140): at most {@link #MAX_LENGTH} characters of
 * letters, digits, spaces, dashes and apostrophes. Spaces at the ends are dropped and several
 * spaces in a row become one. An empty name means "no name": the fish is shown as "Fish 2" again.
 */
public final class FishNames {

    /** Longest name; it still fits on the fish card and on the inventory cards. */
    public static final int MAX_LENGTH = 12;

    private FishNames() {
    }

    /** True if this character may be part of a name. */
    public static boolean allowed(char c) {
        return Character.isLetterOrDigit(c) || c == ' ' || c == '-' || c == '\'';
    }

    /**
     * Turns what the child typed into the name to save.
     *
     * @param typed the text, may be null
     * @return the cleaned name, or null if nothing is left of it
     */
    public static String clean(String typed) {
        if (typed == null) {
            return null;
        }
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < typed.length(); i++) {
            char c = Character.isWhitespace(typed.charAt(i)) ? ' ' : typed.charAt(i);
            if (!allowed(c) || (c == ' ' && (name.isEmpty() || name.charAt(name.length() - 1) == ' '))) {
                continue;
            }
            name.append(c);
        }
        String cut = name.length() > MAX_LENGTH ? name.substring(0, MAX_LENGTH) : name.toString();
        String trimmed = cut.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
