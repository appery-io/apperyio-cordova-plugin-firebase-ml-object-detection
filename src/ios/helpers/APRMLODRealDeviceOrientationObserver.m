//
//  APRMLRealDeviceOrientationObserver.m
//  ML_Kit_Demo_Dev
//
//  Created by Yurii Samoienko on 16.08.2022.
//

#import "APRMLODRealDeviceOrientationObserver.h"
@import CoreMotion;

@interface APRMLODRealDeviceOrientationObserver()

@property (nonatomic) UIDeviceOrientation lastRealDeviceOrientation;
@property (nonatomic) CMMotionManager *motionManager;

@end

@implementation APRMLODRealDeviceOrientationObserver

- (instancetype)init {
    self = [super init];
    if (self) {
        self.lastRealDeviceOrientation = UIDevice.currentDevice.orientation;
        [self start];
        [[NSNotificationCenter defaultCenter] addObserver:self
                                                    selector:@selector(didRotateDeviceChangeNotification:)
                                                        name:UIDeviceOrientationDidChangeNotification
                                                      object:nil];
    }
    return self;
}

- (void)dealloc {
    [[NSNotificationCenter defaultCenter] removeObserver:self];
}

- (UIDeviceOrientation)orientation {
    return self.lastRealDeviceOrientation;
}

- (void)didRotateDeviceChangeNotification:(NSNotification *)notification {
    UIInterfaceOrientation newOrientation =  [UIApplication sharedApplication].statusBarOrientation;
    if (newOrientation == UIInterfaceOrientationPortrait) {
        [self start];
    } else {
        [self stop];
        // phone orientation is definitely not locked - user can lock it only in portrait orientation
        self.lastRealDeviceOrientation = UIDevice.currentDevice.orientation;
    }
}

- (void)start {
    __weak __typeof__(self) weakSelf = self;
    [self.motionManager startAccelerometerUpdatesToQueue:[NSOperationQueue currentQueue] withHandler:^(CMAccelerometerData * _Nullable accelerometerData, NSError * _Nullable error) {
        __typeof__(self) strongSelf = weakSelf;
        if (strongSelf == nil) {
            return;
        }
        
        if (error != nil) {
            
        } else {
            UIDeviceOrientation realNewOrientation;
            CMAcceleration acceleration = accelerometerData.acceleration;
            realNewOrientation = UIDeviceOrientationUnknown;
            if (acceleration.x >= 0.75) {
                realNewOrientation = UIDeviceOrientationLandscapeRight;
            }
            else if (acceleration.x <= -0.75) {
                realNewOrientation = UIDeviceOrientationLandscapeLeft;
            }
            else if (acceleration.y <= -0.75) {
                realNewOrientation = UIDeviceOrientationPortrait;
            }
            else if (acceleration.y >= 0.75) {
                realNewOrientation = UIDeviceOrientationPortraitUpsideDown;
            }
            else {
                // Consider same as last time
                return;
            }
            
            if (realNewOrientation == strongSelf.lastRealDeviceOrientation) {
                return;
            }
            strongSelf.lastRealDeviceOrientation = realNewOrientation;
        }
    }];
}

- (void)stop {
    [self.motionManager stopAccelerometerUpdates];
}

#pragma mark - Private Functions

- (CMMotionManager *)motionManager {
    if (_motionManager == nil) {
        _motionManager = [[CMMotionManager alloc] init];
        _motionManager.accelerometerUpdateInterval = 0.2;
        _motionManager.gyroUpdateInterval = 0.2;
    }
    return _motionManager;
}

@end
