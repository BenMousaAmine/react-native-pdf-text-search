//
//  RectMath.swift
//  react-native-pdf-text-search
//
//  Created by Amine Ben Moussa on 22/08/24.
//

import CoreGraphics
import Foundation

enum RectMath {

    static func clamp01(_ value: CGFloat) -> CGFloat {
        guard value.isFinite else { return 0 }
        return min(max(value, 0), 1)
    }

    static func normalize(rect: CGRect, in pageBounds: CGRect, rotation: Int) -> [String: CGFloat] {
        guard pageBounds.width > 0, pageBounds.height > 0 else {
            return ["x": 0, "y": 0, "width": 0, "height": 0]
        }

        var x = (rect.minX - pageBounds.minX) / pageBounds.width
        var y = (pageBounds.maxY - rect.maxY) / pageBounds.height
        var w = rect.width / pageBounds.width
        var h = rect.height / pageBounds.height

        switch ((rotation % 360) + 360) % 360 {
        case 90:
            let nx = 1 - y - h, ny = x
            (x, y, w, h) = (nx, ny, h, w)
        case 180:
            (x, y) = (1 - x - w, 1 - y - h)
        case 270:
            let nx = y, ny = 1 - x - w
            (x, y, w, h) = (nx, ny, h, w)
        default:
            break
        }

        return [
            "x": clamp01(x),
            "y": clamp01(y),
            "width": clamp01(w),
            "height": clamp01(h),
        ]
    }

    static func isWholeWord(text: String, in pageText: String) -> Bool {
        guard let range = pageText.range(of: text) else { return true }

        let alphanumerics = CharacterSet.alphanumerics
        if range.lowerBound > pageText.startIndex {
            let before = pageText[pageText.index(before: range.lowerBound)]
            if before.unicodeScalars.allSatisfy({ alphanumerics.contains($0) }) { return false }
        }
        if range.upperBound < pageText.endIndex {
            let after = pageText[range.upperBound]
            if after.unicodeScalars.allSatisfy({ alphanumerics.contains($0) }) { return false }
        }
        return true
    }
}
