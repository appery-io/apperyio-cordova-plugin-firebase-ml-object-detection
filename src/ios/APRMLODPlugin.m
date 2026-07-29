
#import <Foundation/Foundation.h>
#import "APRMLODPlugin.h"

@implementation APRMLODPlugin

- (void)sendPluginResult:(CDVPluginResult *)result fromCommand:(CDVInvokedUrlCommand *)command {
    [self.commandDelegate sendPluginResult:result callbackId:command.callbackId];
}

- (void)sendPluginResultDictionary:(NSDictionary *)dictionary fromCommand:(CDVInvokedUrlCommand *)command {
    [self sendPluginResult:[CDVPluginResult resultWithStatus:CDVCommandStatus_OK messageAsDictionary:dictionary]
               fromCommand:command];
}

- (void)sendPluginResultArray:(NSArray *)array fromCommand:(CDVInvokedUrlCommand *)command {
    [self sendPluginResult:[CDVPluginResult resultWithStatus:CDVCommandStatus_OK messageAsArray:array]
               fromCommand:command];
}

- (void)sendPluginResultOkFromCommand:(CDVInvokedUrlCommand *)command {
    [self sendPluginResult:[CDVPluginResult resultWithStatus:CDVCommandStatus_OK]
               fromCommand:command];
}

- (void)sendPluginResultError:(NSError *)error fromCommand:(CDVInvokedUrlCommand *)command {
    [self sendPluginResultErrorMessage:error.localizedDescription
                           fromCommand:command];
}

- (void)sendPluginResultErrorMessage:(NSString *)message fromCommand:(CDVInvokedUrlCommand *)command {
    [self.commandDelegate runInBackground:^{
        CDVPluginResult *pluginResult = [CDVPluginResult resultWithStatus:CDVCommandStatus_ERROR messageAsString:message];
        [self sendPluginResult:pluginResult fromCommand:command];
    }];
}

@end
