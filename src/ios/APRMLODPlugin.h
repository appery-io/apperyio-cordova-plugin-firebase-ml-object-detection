
#ifndef APRMLPlugin_h
#define APRMLPlugin_h

#import <Cordova/CDVPlugin.h>

@interface APRMLODPlugin : CDVPlugin

- (void)sendPluginResult:(CDVPluginResult *)result fromCommand:(CDVInvokedUrlCommand *)command;
- (void)sendPluginResultDictionary:(NSDictionary *)dictionary fromCommand:(CDVInvokedUrlCommand *)command;
- (void)sendPluginResultArray:(NSArray *)array fromCommand:(CDVInvokedUrlCommand *)command;
- (void)sendPluginResultOkFromCommand:(CDVInvokedUrlCommand *)command;

- (void)sendPluginResultError:(NSError *)error fromCommand:(CDVInvokedUrlCommand *)command;
- (void)sendPluginResultErrorMessage:(NSString *)message fromCommand:(CDVInvokedUrlCommand *)command;

@end

#endif /* APRMLPlugin_h */
