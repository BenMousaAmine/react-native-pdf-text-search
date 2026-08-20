//
//  PdfTextSearch.swift
//  react-native-pdf-text-search
//
//  Created by Amine Ben Moussa on 22/08/24.
//

import Foundation
import PDFKit
import React

@objc(PdfTextSearch)
class PdfTextSearch: NSObject {

    @objc(searchPDF:query:options:resolver:rejecter:)
    func searchPDF(
        filePath: String,
        query: String,
        options: NSDictionary?,
        resolver: @escaping RCTPromiseResolveBlock,
        rejecter: @escaping RCTPromiseRejectBlock
    ) {
        DispatchQueue.global(qos: .userInitiated).async {
            guard !query.isEmpty else {
                DispatchQueue.main.async { resolver(["matches": []]) }
                return
            }

            let path = filePath.hasPrefix("file://")
                ? String(filePath.dropFirst("file://".count))
                : filePath

            guard FileManager.default.fileExists(atPath: path) else {
                DispatchQueue.main.async {
                    rejecter("E_FILE_NOT_FOUND", "No PDF at \(path)", nil as NSError?)
                }
                return
            }
            guard let document = PDFDocument(url: URL(fileURLWithPath: path)) else {
                DispatchQueue.main.async {
                    rejecter("E_OPEN_FAILED", "Could not open the PDF document.", nil as NSError?)
                }
                return
            }

            let caseSensitive = (options?["caseSensitive"] as? NSNumber)?.boolValue ?? false
            let wholeWord = (options?["wholeWord"] as? NSNumber)?.boolValue ?? false
            let startPage = max(1, (options?["startPage"] as? NSNumber)?.intValue ?? 1)
            let endPage = min(
                document.pageCount,
                (options?["endPage"] as? NSNumber)?.intValue ?? document.pageCount
            )

            var searchOptions: NSString.CompareOptions = []
            if !caseSensitive { searchOptions.insert(.caseInsensitive) }
            if wholeWord { searchOptions.insert(.literal) }

            var matches: [[String: Any]] = []

            for selection in document.findString(query, withOptions: searchOptions) {
                guard let page = selection.pages.first else { continue }
                let pageIndex = document.index(for: page)
                let pageNumber = pageIndex + 1
                guard pageNumber >= startPage && pageNumber <= endPage else { continue }

                let matchedText = selection.string ?? query
                if wholeWord && !Self.isWholeWord(selection: selection, in: page, text: matchedText) {
                    continue
                }

                let pageBounds = page.bounds(for: .mediaBox)
                let lineSelections = selection.selectionsByLine()
                let rects = (lineSelections.isEmpty ? [selection] : lineSelections)
                    .map { $0.bounds(for: page) }
                    .filter { !$0.isNull && !$0.isEmpty }
                    .map { Self.normalize(rect: $0, in: pageBounds, rotation: page.rotation) }

                matches.append([
                    "page": pageNumber,
                    "text": matchedText,
                    "rects": rects,
                ])
            }

            DispatchQueue.main.async { resolver(["matches": matches]) }
        }
    }

    private static func isWholeWord(selection: PDFSelection, in page: PDFPage, text: String) -> Bool {
        guard let pageText = page.string else { return true }
        return RectMath.isWholeWord(text: text, in: pageText)
    }

    private static func normalize(rect: CGRect, in pageBounds: CGRect, rotation: Int) -> [String: Any] {
        return RectMath.normalize(rect: rect, in: pageBounds, rotation: rotation)
    }

    @objc
    static func requiresMainQueueSetup() -> Bool {
        return false
    }
}
