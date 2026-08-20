package com.pdftextsearch;

import java.util.ArrayList;
import java.util.List;

public final class RectMath {

    public static final class Glyph {
        public final float x;
        public final float y;
        public final float width;
        public final float height;

        public Glyph(float x, float y, float width, float height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }

    public static final class Rect {
        public final float x;
        public final float y;
        public final float width;
        public final float height;

        public Rect(float x, float y, float width, float height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }

    private RectMath() {}

    public static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, value));
    }

    public static boolean isWholeWord(String text, int from, int to) {
        if (from > 0 && Character.isLetterOrDigit(text.charAt(from - 1))) {
            return false;
        }
        return to >= text.length() || !Character.isLetterOrDigit(text.charAt(to));
    }

    public static boolean startsNewLine(Glyph glyph, float currentLineY) {
        return Math.abs(glyph.y - currentLineY) > Math.max(glyph.height, 1f) / 2f;
    }

    public static List<List<Glyph>> groupByLine(List<Glyph> glyphs) {
        List<List<Glyph>> lines = new ArrayList<>();
        List<Glyph> line = new ArrayList<>();
        float lineY = Float.NaN;

        for (Glyph glyph : glyphs) {
            if (glyph == null) {
                continue;
            }
            if (!line.isEmpty() && startsNewLine(glyph, lineY)) {
                lines.add(line);
                line = new ArrayList<>();
            }
            if (line.isEmpty()) {
                lineY = glyph.y;
            }
            line.add(glyph);
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }

    public static Rect normalize(List<Glyph> line, float pageWidth, float pageHeight) {
        if (line.isEmpty() || pageWidth <= 0 || pageHeight <= 0) {
            return null;
        }

        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        for (Glyph glyph : line) {
            minX = Math.min(minX, glyph.x);
            minY = Math.min(minY, glyph.y - glyph.height);
            maxX = Math.max(maxX, glyph.x + glyph.width);
            maxY = Math.max(maxY, glyph.y);
        }

        return new Rect(
                clamp01(minX / pageWidth),
                clamp01(minY / pageHeight),
                clamp01((maxX - minX) / pageWidth),
                clamp01((maxY - minY) / pageHeight));
    }

    public static float pageWidth(float mediaWidth, float mediaHeight, int rotation) {
        return isSwapped(rotation) ? mediaHeight : mediaWidth;
    }

    public static float pageHeight(float mediaWidth, float mediaHeight, int rotation) {
        return isSwapped(rotation) ? mediaWidth : mediaHeight;
    }

    private static boolean isSwapped(int rotation) {
        int normalized = ((rotation % 360) + 360) % 360;
        return normalized == 90 || normalized == 270;
    }
}
