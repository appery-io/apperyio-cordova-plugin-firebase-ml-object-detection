//
//  APRMLRealDeviceOrientationObserver.h
//  ML_Kit_Demo_Dev
//
//  Created by Yurii Samoienko on 16.08.2022.
//

#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

/*
    Reason to exist:
    UIDevice.currentDevice.orientation returns not valid phone orientation in space if user locked his phone orientation.
    The observer class resolves this problem - you always get real phone orientation in space.
*/

@interface APRMLODRealDeviceOrientationObserver : NSObject

@property (nonatomic, readonly) UIDeviceOrientation orientation;

@end

NS_ASSUME_NONNULL_END
