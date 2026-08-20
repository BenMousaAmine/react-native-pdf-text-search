package com.pdftextsearch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RectMathTest {

    private static final float EPS = 0.0001f;

    private static RectMath.Glyph glyph(float x, float y) {
        return new RectMath.Glyph(x, y, 10f, 12f);
    }

    @Test
    public void clampKeepsValuesInsideTheUnitRange() {
        assertEquals(0f, RectMath.clamp01(-0.5f), EPS);
        assertEquals(1f, RectMath.clamp01(1.5f), EPS);
        assertEquals(0.25f, RectMath.clamp01(0.25f), EPS);
    }

    @Test
    public void clampTurnsNaNIntoZeroRatherThanPropagatingIt() {
        assertEquals(0f, RectMath.clamp01(Float.NaN), EPS);
    }

    @Test
    public void normalizedRectIsRelativeToThePage() {
        List<RectMath.Glyph> line = Arrays.asList(new RectMath.Glyph(100f, 200f, 50f, 20f));

        RectMath.Rect rect = RectMath.normalize(line, 1000f, 2000f);

        assertEquals(0.1f, rect.x, EPS);
        assertEquals(0.09f, rect.y, EPS);
        assertEquals(0.05f, rect.width, EPS);
        assertEquals(0.01f, rect.height, EPS);
    }

    @Test
    public void normalizedRectStaysWithinTheUnitSquare() {
        List<RectMath.Glyph> line = Arrays.asList(new RectMath.Glyph(900f, 100f, 500f, 20f));

        RectMath.Rect rect = RectMath.normalize(line, 1000f, 1000f);

        assertTrue(rect.x >= 0f && rect.x <= 1f);
        assertTrue(rect.width >= 0f && rect.width <= 1f);
    }

    @Test
    public void aRectSpansEveryGlyphOnTheLine() {
        List<RectMath.Glyph> line = Arrays.asList(
                new RectMath.Glyph(100f, 200f, 10f, 12f),
                new RectMath.Glyph(110f, 200f, 10f, 12f),
                new RectMath.Glyph(120f, 200f, 10f, 12f));

        RectMath.Rect rect = RectMath.normalize(line, 1000f, 1000f);

        assertEquals(0.1f, rect.x, EPS);
        assertEquals(0.03f, rect.width, EPS);
    }

    @Test
    public void normalizeRefusesDegeneratePages() {
        List<RectMath.Glyph> line = Arrays.asList(glyph(10f, 10f));

        assertNull(RectMath.normalize(line, 0f, 100f));
        assertNull(RectMath.normalize(line, 100f, 0f));
        assertNull(RectMath.normalize(new ArrayList<RectMath.Glyph>(), 100f, 100f));
    }

    @Test
    public void glyphsOnTheSameBaselineFormOneLine() {
        List<RectMath.Glyph> glyphs = Arrays.asList(glyph(10f, 100f), glyph(20f, 100f), glyph(30f, 100f));

        assertEquals(1, RectMath.groupByLine(glyphs).size());
    }

    @Test
    public void aBaselineJumpStartsANewLine() {
        List<RectMath.Glyph> glyphs = Arrays.asList(glyph(10f, 100f), glyph(10f, 130f));

        List<List<RectMath.Glyph>> lines = RectMath.groupByLine(glyphs);

        assertEquals(2, lines.size());
        assertEquals(1, lines.get(0).size());
        assertEquals(1, lines.get(1).size());
    }

    @Test
    public void smallBaselineJitterDoesNotSplitALine() {
        List<RectMath.Glyph> glyphs = Arrays.asList(glyph(10f, 100f), glyph(20f, 102f));

        assertEquals(1, RectMath.groupByLine(glyphs).size());
    }

    @Test
    public void separatorPlaceholdersAreSkipped() {
        List<RectMath.Glyph> glyphs = Arrays.asList(glyph(10f, 100f), null, glyph(20f, 100f));

        List<List<RectMath.Glyph>> lines = RectMath.groupByLine(glyphs);

        assertEquals(1, lines.size());
        assertEquals(2, lines.get(0).size());
    }

    @Test
    public void aWrappedMatchProducesOneRectPerLine() {
        List<RectMath.Glyph> glyphs = Arrays.asList(
                glyph(500f, 100f), glyph(510f, 100f),
                glyph(50f, 140f), glyph(60f, 140f));

        List<List<RectMath.Glyph>> lines = RectMath.groupByLine(glyphs);

        assertEquals(2, lines.size());
        assertEquals(0.5f, RectMath.normalize(lines.get(0), 1000f, 1000f).x, EPS);
        assertEquals(0.05f, RectMath.normalize(lines.get(1), 1000f, 1000f).x, EPS);
    }

    @Test
    public void rotationBy90SwapsThePageAxes() {
        assertEquals(800f, RectMath.pageWidth(600f, 800f, 90), EPS);
        assertEquals(600f, RectMath.pageHeight(600f, 800f, 90), EPS);
        assertEquals(800f, RectMath.pageWidth(600f, 800f, 270), EPS);
    }

    @Test
    public void rotationBy0Or180LeavesTheAxesAlone() {
        assertEquals(600f, RectMath.pageWidth(600f, 800f, 0), EPS);
        assertEquals(600f, RectMath.pageWidth(600f, 800f, 180), EPS);
        assertEquals(800f, RectMath.pageHeight(600f, 800f, 180), EPS);
    }

    @Test
    public void negativeAndOverflowingRotationsAreNormalized() {
        assertEquals(800f, RectMath.pageWidth(600f, 800f, -270), EPS);
        assertEquals(800f, RectMath.pageWidth(600f, 800f, 450), EPS);
        assertEquals(600f, RectMath.pageWidth(600f, 800f, 360), EPS);
    }

    @Test
    public void wholeWordRejectsMatchesInsideALongerWord() {
        assertFalse(RectMath.isWholeWord("sustainability", 0, 7));
        assertFalse(RectMath.isWholeWord("unsustainable", 2, 13));
    }

    @Test
    public void wholeWordAcceptsMatchesDelimitedBySpaceOrEdges() {
        assertTrue(RectMath.isWholeWord("the sustain report", 4, 11));
        assertTrue(RectMath.isWholeWord("sustain", 0, 7));
        assertTrue(RectMath.isWholeWord("a sustain", 2, 9));
    }

    @Test
    public void punctuationCountsAsAWordBoundary() {
        assertTrue(RectMath.isWholeWord("(sustain)", 1, 8));
        assertTrue(RectMath.isWholeWord("sustain, report", 0, 7));
    }
}
