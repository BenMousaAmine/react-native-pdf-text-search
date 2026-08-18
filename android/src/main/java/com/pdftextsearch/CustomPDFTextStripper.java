package com.pdftextsearch;

import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.text.TextPosition;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CustomPDFTextStripper extends PDFTextStripper {

    private final StringBuilder textBuilder = new StringBuilder();
    private final List<TextPosition> textPositionList = new ArrayList<>();

    public CustomPDFTextStripper() throws IOException {
        super();
    }

    @Override
    protected void processTextPosition(TextPosition text) {
        super.processTextPosition(text);

        String unicode = text.getUnicode();
        if (unicode == null || unicode.isEmpty()) {
            return;
        }

        textBuilder.append(unicode);
        for (int i = 0; i < unicode.length(); i++) {
            textPositionList.add(text);
        }
    }

    @Override
    protected void writeLineSeparator() throws IOException {
        super.writeLineSeparator();
        textBuilder.append('\n');
        textPositionList.add(null);
    }

    @Override
    protected void writeWordSeparator() throws IOException {
        super.writeWordSeparator();
        textBuilder.append(' ');
        textPositionList.add(null);
    }

    public String getPageText() {
        return textBuilder.toString();
    }

    public List<TextPosition> getTextPositions() {
        return new ArrayList<>(textPositionList);
    }

    public void clearData() {
        textBuilder.setLength(0);
        textPositionList.clear();
    }
}
