import { NativeModules } from 'react-native';

const { PdfTextSearch } = NativeModules;

const MISSING_MODULE =
  'react-native-pdf-text-search: native module not found. Rebuild the app after ' +
  'installing (pod install on iOS, gradle sync on Android). Requires a custom dev ' +
  'client — it does not work in Expo Go.';

export function searchPDF(filePath, query, options = {}) {
  if (!PdfTextSearch) {
    return Promise.reject(new Error(MISSING_MODULE));
  }
  return PdfTextSearch.searchPDF(filePath, query, options);
}

export default { searchPDF };
