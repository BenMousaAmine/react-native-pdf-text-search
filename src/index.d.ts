export interface NormalizedRect {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface PDFMatch {
  page: number;
  text: string;
  rects: NormalizedRect[];
}

export interface PDFSearchOptions {
  caseSensitive?: boolean;
  wholeWord?: boolean;
  startPage?: number;
  endPage?: number;
}

export interface PDFSearchResult {
  matches: PDFMatch[];
}

export function searchPDF(
  filePath: string,
  query: string,
  options?: PDFSearchOptions,
): Promise<PDFSearchResult>;

declare const _default: { searchPDF: typeof searchPDF };
export default _default;
