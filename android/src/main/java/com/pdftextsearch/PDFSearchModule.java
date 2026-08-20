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
                            if (wholeWord && !RectMath.isWholeWord(pageText, from, to)) {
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

    private WritableArray buildNormalizedRects(List<TextPosition> positions, PDPage page) {
        WritableArray rects = Arguments.createArray();

        PDRectangle mediaBox = page.getMediaBox();
        int rotation = page.getRotation();
        float pageWidth = RectMath.pageWidth(mediaBox.getWidth(), mediaBox.getHeight(), rotation);
        float pageHeight = RectMath.pageHeight(mediaBox.getWidth(), mediaBox.getHeight(), rotation);

        List<RectMath.Glyph> glyphs = new ArrayList<>();
        for (TextPosition position : positions) {
            if (position == null) {
                glyphs.add(null);
                continue;
            }
            glyphs.add(new RectMath.Glyph(
                    position.getXDirAdj(),
                    position.getYDirAdj(),
                    position.getWidthDirAdj(),
                    position.getHeightDir()));
        }

        for (List<RectMath.Glyph> line : RectMath.groupByLine(glyphs)) {
            RectMath.Rect rect = RectMath.normalize(line, pageWidth, pageHeight);
            if (rect == null) {
                continue;
            }
            WritableMap map = Arguments.createMap();
            map.putDouble("x", rect.x);
            map.putDouble("y", rect.y);
            map.putDouble("width", rect.width);
            map.putDouble("height", rect.height);
            rects.pushMap(map);
        }

        return rects;
    }
}
