import CoreGraphics
import XCTest

@testable import RectMathLib

final class RectMathTests: XCTestCase {

    private let eps: CGFloat = 0.0001

    func testClampKeepsValuesInsideTheUnitRange() {
        XCTAssertEqual(RectMath.clamp01(-0.5), 0, accuracy: eps)
        XCTAssertEqual(RectMath.clamp01(1.5), 1, accuracy: eps)
        XCTAssertEqual(RectMath.clamp01(0.25), 0.25, accuracy: eps)
    }

    func testClampTurnsNonFiniteValuesIntoZero() {
        XCTAssertEqual(RectMath.clamp01(.nan), 0, accuracy: eps)
        XCTAssertEqual(RectMath.clamp01(.infinity), 0, accuracy: eps)
    }

    func testNormalizedRectIsRelativeToThePage() {
        let page = CGRect(x: 0, y: 0, width: 1000, height: 2000)
        let rect = CGRect(x: 100, y: 1800, width: 50, height: 20)

        let out = RectMath.normalize(rect: rect, in: page, rotation: 0)

        XCTAssertEqual(out["x"]!, 0.1, accuracy: eps)
        XCTAssertEqual(out["width"]!, 0.05, accuracy: eps)
        XCTAssertEqual(out["height"]!, 0.01, accuracy: eps)
    }

    func testYIsFlippedSoTheOriginIsTopLeft() {
        let page = CGRect(x: 0, y: 0, width: 1000, height: 1000)
        // PDFKit puts the origin bottom-left: a rect near the top has a high y.
        let nearTop = CGRect(x: 0, y: 900, width: 100, height: 100)

        let out = RectMath.normalize(rect: nearTop, in: page, rotation: 0)

        XCTAssertEqual(out["y"]!, 0, accuracy: eps)
    }

    func testABottomRectEndsUpNearOne() {
        let page = CGRect(x: 0, y: 0, width: 1000, height: 1000)
        let nearBottom = CGRect(x: 0, y: 0, width: 100, height: 100)

        let out = RectMath.normalize(rect: nearBottom, in: page, rotation: 0)

        XCTAssertEqual(out["y"]!, 0.9, accuracy: eps)
    }

    func testAPageOriginOffsetIsAccountedFor() {
        let page = CGRect(x: 100, y: 100, width: 1000, height: 1000)
        let rect = CGRect(x: 100, y: 1000, width: 100, height: 100)

        let out = RectMath.normalize(rect: rect, in: page, rotation: 0)

        XCTAssertEqual(out["x"]!, 0, accuracy: eps)
    }

    func testDegeneratePagesYieldZeroes() {
        let page = CGRect(x: 0, y: 0, width: 0, height: 100)

        let out = RectMath.normalize(rect: CGRect(x: 0, y: 0, width: 10, height: 10),
                                     in: page, rotation: 0)

        XCTAssertEqual(out["x"]!, 0, accuracy: eps)
        XCTAssertEqual(out["width"]!, 0, accuracy: eps)
    }

    func testEveryComponentStaysInsideTheUnitSquare() {
        let page = CGRect(x: 0, y: 0, width: 100, height: 100)
        let oversized = CGRect(x: -50, y: -50, width: 500, height: 500)

        let out = RectMath.normalize(rect: oversized, in: page, rotation: 0)

        for key in ["x", "y", "width", "height"] {
            XCTAssertGreaterThanOrEqual(out[key]!, 0)
            XCTAssertLessThanOrEqual(out[key]!, 1)
        }
    }

    func testRotationBy180MirrorsBothAxes() {
        let page = CGRect(x: 0, y: 0, width: 1000, height: 1000)
        let rect = CGRect(x: 0, y: 900, width: 100, height: 100)

        let out = RectMath.normalize(rect: rect, in: page, rotation: 180)

        XCTAssertEqual(out["x"]!, 0.9, accuracy: eps)
        XCTAssertEqual(out["y"]!, 0.9, accuracy: eps)
    }

    func testRotationBy90SwapsWidthAndHeight() {
        let page = CGRect(x: 0, y: 0, width: 1000, height: 1000)
        let wide = CGRect(x: 0, y: 900, width: 200, height: 100)

        let out = RectMath.normalize(rect: wide, in: page, rotation: 90)

        XCTAssertEqual(out["width"]!, 0.1, accuracy: eps)
        XCTAssertEqual(out["height"]!, 0.2, accuracy: eps)
    }

    func testNegativeAndOverflowingRotationsBehaveLikeTheirModulo() {
        let page = CGRect(x: 0, y: 0, width: 1000, height: 1000)
        let rect = CGRect(x: 0, y: 900, width: 200, height: 100)

        let at90 = RectMath.normalize(rect: rect, in: page, rotation: 90)
        let atMinus270 = RectMath.normalize(rect: rect, in: page, rotation: -270)
        let at450 = RectMath.normalize(rect: rect, in: page, rotation: 450)

        XCTAssertEqual(at90["x"]!, atMinus270["x"]!, accuracy: eps)
        XCTAssertEqual(at90["x"]!, at450["x"]!, accuracy: eps)
    }

    func testWholeWordRejectsMatchesInsideALongerWord() {
        XCTAssertFalse(RectMath.isWholeWord(text: "sustain", in: "sustainability"))
        XCTAssertFalse(RectMath.isWholeWord(text: "sustain", in: "unsustainable"))
    }

    func testWholeWordAcceptsMatchesDelimitedBySpaceOrEdges() {
        XCTAssertTrue(RectMath.isWholeWord(text: "sustain", in: "the sustain report"))
        XCTAssertTrue(RectMath.isWholeWord(text: "sustain", in: "sustain"))
    }

    func testPunctuationCountsAsAWordBoundary() {
        XCTAssertTrue(RectMath.isWholeWord(text: "sustain", in: "(sustain)"))
        XCTAssertTrue(RectMath.isWholeWord(text: "sustain", in: "sustain, report"))
    }
}
