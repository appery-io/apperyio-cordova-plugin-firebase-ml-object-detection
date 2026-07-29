#ifndef APRMLBaseCameraViewController_H
#define APRMLBaseCameraViewController_H

#import <UIKit/UIKit.h>
@import AVFoundation;

NS_ASSUME_NONNULL_BEGIN

@interface APRMLODBaseCameraViewController: UIViewController <AVCaptureVideoDataOutputSampleBufferDelegate>

@property (nonatomic, nonnull) AVCaptureVideoPreviewLayer *previewLayer;
@property (nonatomic) AVCaptureDevicePosition cameraPosition;
@property (nonatomic, nullable) void (^onCaptureOutputSampleBufferFromConnection)(AVCaptureOutput * _Nonnull,CMSampleBufferRef, AVCaptureConnection * _Nonnull);

- (void)postInit;

- (UIImageOrientation)orientationOfPhotoImage;
- (UIImageOrientation)realCameraOrientationInSpace;
- (NSNumber * _Nullable)currentCaptureMaxFramerate;

@end

NS_ASSUME_NONNULL_END

#endif
