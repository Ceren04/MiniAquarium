package com.miniakvaryum.game.feature.tasks;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;

/**
 * Breaks a task title into lines that fit a width (D-121): words go to the next line, and a word
 * longer than a whole line is cut, and the hyphen starts the next line ("Unterwasser" / "-welt").
 * Nothing is cut off,
 * so the note grows instead of hiding the end of the title.
 */
final class TitleLines {

    private TitleLines() {
    }

    /** The title with line breaks ("\n") so that every line fits {@code width} in this font. */
    static String wrap(String title, BitmapFont font, float width) {
        GlyphLayout layout = new GlyphLayout();
        StringBuilder text = new StringBuilder();
        StringBuilder line = new StringBuilder();
        for (String word : title.trim().split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fits(layout, font, candidate, width)) {
                line.setLength(0);
                line.append(candidate);
                continue;
            }
            // Sığmıyor: önceki satırı bitir, kelimeyi yeni satırda dene.
            if (line.length() > 0) {
                newLine(text, line);
            }
            String rest = word;
            String prefix = "";
            while (!fits(layout, font, prefix + rest, width)) {
                // Kelime tek başına bile sığmıyor: sığan en uzun parçayı kes, tire alt satırın başına gelir.
                int cut = longestPiece(layout, font, prefix, rest, width);
                text.append(prefix).append(rest, 0, cut).append('\n');
                rest = rest.substring(cut);
                prefix = "-";
            }
            line.append(prefix).append(rest);
        }
        if (line.length() > 0) {
            text.append(line);
        }
        return text.toString();
    }

    private static void newLine(StringBuilder text, StringBuilder line) {
        text.append(line).append('\n');
        line.setLength(0);
    }

    /** Length of the longest start of {@code word} that still fits after {@code prefix}. */
    private static int longestPiece(GlyphLayout layout, BitmapFont font, String prefix, String word, float width) {
        int cut = 1;
        while (cut < word.length() - 1 && fits(layout, font, prefix + word.substring(0, cut + 1), width)) {
            cut++;
        }
        return cut;
    }

    private static boolean fits(GlyphLayout layout, BitmapFont font, String text, float width) {
        layout.setText(font, text);
        return layout.width <= width;
    }
}
