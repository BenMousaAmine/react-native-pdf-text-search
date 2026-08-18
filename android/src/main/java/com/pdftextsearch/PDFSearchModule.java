package com.pdftextsearch;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableArray;
import com.facebook.react.bridge.WritableMap;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.text.TextPosition;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PDFSearchModule extends ReactContextBaseJavaModule {

    private static boolean resourcesInitialized = false;

    public PDFSearchModule(ReactApplicationContext reactContext) {
        super(reactContext);
    }

    @Override
    public String getName() {
        return "PdfTextSearch";
    }

    @ReactMethod
    public void searchPDF(String filePath, String query, ReadableMap options, Promise promise) {
        new Thread(() -> {
            try {
                if (query == null || query.isEmpty()) {
                    WritableMap empty = Arguments.createMap();
                    empty.putArray("matches", Arguments.createArray());
                    promise.resolve(empty);
                    return;
                }

                if (!resourcesInitialized) {
                    PDFBoxResourceLoader.init(getReactApplicationContext());
                    resourcesInitialized = true;
                }

                String path = filePath != null && filePath.startsWith("file://")
                        ? filePath.substring("file://".length())
                        : filePath;

                File file = new File(path);
                if (!file.exists()) {
                    promise.reject("E_FILE_NOT_FOUND", "No PDF at " + path);
                    return;
                }

                boolean caseSensitive = options != null
                        && options.hasKey("caseSensitive")
                        && options.getBoolean("caseSensitive");
                boolean wholeWord = options != null
                        && options.hasKey("wholeWord")
                        && options.getBoolean("wholeWord");

                try (PDDocument document = PDDocument.load(file)) {
                    int pageCount = document.getNumberOfPages();
                    int startPage = options != null && options.hasKey("startPage")
                            ? Math.max(1, options.getInt("startPage")) : 1;
                    int endPage = options != null && options.hasKey("endPage")
                            ? Math.min(pageCount, options.getInt("endPage")) : pageCount;

                    CustomPDFTextStripper stripper = new CustomPDFTextStripper();
                    WritableArray matches = Arguments.createArray();
                    String needle = caseSensitive ? query : query.toLowerCase();

                    for (int i = startPage - 1; i < endPage; i++) {
                        PDPage page = document.getPage(i);
                        stripper.setStartPage(i + 1);
                        stripper.setEndPage(i + 1);
                        stripper.getText(document);

                        String pageText = stripper.getPageText();
                        List<TextPosition> positions = stripper.getTextPositions();
                        String haystack = caseSensitive ? pageText : pageText.toLowerCase();

                        int from = 0;
                        while ((from = haystack.indexOf(needle, from)) != -1) {
                            int to = from + query.length();
                            if (from >= positions.size()) {
                                break;
                            }
                            if (to > positions.size()) {
                                to = positions.size();
                            }
                            if (wholeWord && !isWholeWord(pageText, from, to)) {
                                from = from + 1;
                                continue;
                            }

                            WritableMap match = Arguments.createMap();
                            match.putInt("page", i + 1);
                            match.putString("text", pageText.substring(from, to));
                            match.putArray("rects",
                                    buildNormalizedRects(positions.subList(from, to), page));
                            matches.pushMap(match);

                            from = to;
                        }

                        stripper.clearData();
                    }

                    WritableMap response = Arguments.createMap();
                    response.putArray("matches", matches);
                    promise.resolve(response);
                }
            } catch (Exception e) {
                promise.reject("E_SEARCH_FAILED", "Failed to search PDF: " + e.getMessage(), e);
            }
        }).start();
    }

    private static boolean isWholeWord(String text, int from, int to) {
        if (from > 0 && Character.isLetterOrDigit(text.charAt(from - 1))) {
            return false;
        }
        return to >= text.length() || !Character.isLetterOrDigit(text.charAt(to));
    }

    private WritableArray buildNormalizedRects(List<TextPosition> positions, PDPage page) {
        WritableArray rects = Arguments.createArray();

        PDRectangle mediaBox = page.getMediaBox();
        int rotation = ((page.getRotation() % 360) + 360) % 360;
        boolean swapped = rotation == 90 || rotation == 270;
        float pageWidth = swapped ? mediaBox.getHeight() : mediaBox.getWidth();
        float pageHeight = swapped ? mediaBox.getWidth() : mediaBox.getHeight();
        if (pageWidth <= 0 || pageHeight <= 0) {
            return rects;
        }

        List<TextPosition> line = new ArrayList<>();
        float lineY = Float.NaN;

        for (TextPosition position : positions) {
            if (position == null) {
                continue;
            }
            float y = position.getYDirAdj();
            float height = position.getHeightDir();
            if (!line.isEmpty() && Math.abs(y - lineY) > Math.max(height, 1f) / 2f) {
                pushRect(rects, line, pageWidth, pageHeight);
                line = new ArrayList<>();
            }
            if (line.isEmpty()) {
                lineY = y;
            }
            line.add(position);
        }
        pushRect(rects, line, pageWidth, pageHeight);

        return rects;
    }

    private void pushRect(
            WritableArray rects,
            List<TextPosition> line,
            float pageWidth,
            float pageHeight) {
        if (line.isEmpty()) {
            return;
        }

        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        for (TextPosition position : line) {
            float x = position.getXDirAdj();
            float y = position.getYDirAdj();
            float h = position.getHeightDir();
            float w = position.getWidthDirAdj();

            minX = Math.min(minX, x);
            minY = Math.min(minY, y - h);
            maxX = Math.max(maxX, x + w);
            maxY = Math.max(maxY, y);
        }

        float x = minX / pageWidth;
        float y = minY / pageHeight;
        float w = (maxX - minX) / pageWidth;
        float h = (maxY - minY) / pageHeight;

        WritableMap map = Arguments.createMap();
        map.putDouble("x", clamp01(x));
        map.putDouble("y", clamp01(y));
        map.putDouble("width", clamp01(w));
        map.putDouble("height", clamp01(h));
        rects.pushMap(map);
    }

    private static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, value));
    }
}
