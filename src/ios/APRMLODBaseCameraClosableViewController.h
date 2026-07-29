//
//  APRMLBaseCameraClosableViewController.h
//  ML_Kit_Demo_Dev
//
//  Created by Yurii Samoienko on 15.07.2022.
//

#ifndef APRMLBaseCameraClosableViewController_H
#define APRMLBaseCameraClosableViewController_H

#import "APRMLODBaseCameraViewController.h"

NS_ASSUME_NONNULL_BEGIN

@interface APRMLODBaseCameraClosableViewController : APRMLODBaseCameraViewController

@property (nonatomic) UIButton *stopButton;
@property (nonatomic, nullable) NSNumber *delayMiliseconds; // doesn't effect capturing itself - use 'isDelayExpired' flag to process captured image eaxh XX miliseconds
@property (nonatomic, nullable) void (^closeCallback)(void);

- (BOOL)isDelayExpired; // returns YES if configured delay expired after [captureOutput:didOutputSampleBuffer:fromConnection]; is reseted to NO on next capture

@end

NS_ASSUME_NONNULL_END

#endif
