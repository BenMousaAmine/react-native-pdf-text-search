//
//  PdfTextSearch.m
//  react-native-pdf-text-search
//
//  Created by Amine Ben Moussa on 22/08/24.
//

#import <React/RCTBridgeModule.h>

@interface RCT_EXTERN_MODULE(PdfTextSearch, NSObject)

RCT_EXTERN_METHOD(searchPDF:(NSString *)filePath
                  query:(NSString *)query
                  options:(NSDictionary *)options
                  resolver:(RCTPromiseResolveBlock)resolver
                  rejecter:(RCTPromiseRejectBlock)rejecter)

@end
