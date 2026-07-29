
@import Foundation;
@import MLKitCommon;
@import MLKitVision;
@import MLKitObjectDetection;
@import MLKitObjectDetectionCommon;
@import MLKitObjectDetectionCustom;

#import "APRMLODPlugin.h"
#import "APRMLODBaseCameraClosableViewController.h"
#import "APRMLODImageEncoder.h"
#import "APRMLODDetectorOptions.h"

enum ObjectCategory {
    ObjectCategory_UNKNOWN = 0,
    ObjectCategory_HOME_GOOD = 1,
    ObjectCategory_FASHION_GOOD = 2,
    ObjectCategoty_FOOD = 3,
    ObjectCategory_PLACE = 4,
    ObjectCategory_PLANT = 5
};

@interface APRMLODPlugin (ObjectRecognizer)

- (void)recognizeObject:(CDVInvokedUrlCommand *)command;
- (void)startRealTimeObjectDetection:(CDVInvokedUrlCommand *)command;
- (void)stopRealTimeObjectDetection:(CDVInvokedUrlCommand *)command;

@end

@implementation APRMLODPlugin (ObjectRecognizer)

- (void)recognizeObject:(CDVInvokedUrlCommand *)command {
    NSString *imageUrlOrBase64Data = nil;
    NSUInteger detectionMode;
    BOOL multipleObjects;
    BOOL classifyObjects;
    BOOL useBase64;
    BOOL detectedObjectImageData; // 'frameImageData'; include base64 of face from area of green rectangle
    NSUInteger encodingType; // EncodingType
    NSUInteger detectedImageResultType; // CameraResultType
    
    BOOL argsAreValid = [self getStringArumentOfCommand: command atIndex:0 to:&imageUrlOrBase64Data]
                     && [self getUIntArgumentOfCommand: command atIndex:1 to:&detectionMode]
                     && [self getBoolArgumentOfCommand: command atIndex:2 to:&multipleObjects]
                     && [self getBoolArgumentOfCommand: command atIndex:3 to:&classifyObjects]
                     && [self getBoolArgumentOfCommand: command atIndex:5 to:&useBase64]
                     && [self getBoolArgumentOfCommand: command atIndex:6 to:&detectedObjectImageData]
                     && [self getUIntArgumentOfCommand:command atIndex:7 withMinValue:0 andMaxValue:1 to:&encodingType]
                     && [self getUIntArgumentOfCommand:command atIndex:8 withMinValue:0 andMaxValue:1 to:&detectedImageResultType];
    
    if (!argsAreValid) {
        [self sendPluginResultErrorMessage:@"Invalid arguments" fromCommand:command];
        return;
    }
    
    NSString *customModelUrl = [command argumentAtIndex:4];
    NSString *customModelPath = nil;
    
    if ([customModelUrl isKindOfClass:[NSString class]]) {
        customModelPath = [[NSURL URLWithString:customModelUrl] path];
    }
    
    [self.commandDelegate runInBackground:^{
        UIImage *photoImage = useBase64 ? [self getImageWithBase64String:imageUrlOrBase64Data] : [self getImageWithUrlString:imageUrlOrBase64Data];
        
        if (!photoImage)
        {
            // this problem exist, when filePath contains .jpg and etc. types and useBase64 == true and vice versa. As a result - fatal error
            [self.commandDelegate sendPluginResult:[CDVPluginResult resultWithStatus:CDVCommandStatus_ERROR messageAsString: @"Conflict between file type and useBase64 param"]
                                        callbackId:command.callbackId];

            return;
        }
        
        
        MLKVisionImage *visionImage = [[MLKVisionImage alloc] initWithImage:photoImage];// useBase64 ? [MLKVisionImage imageWithBase64String:imageUrlOrBase64Data] : [MLKVisionImage imageWithURLPath: imageUrlOrBase64Data];
        if (!visionImage)
        {
            [self.commandDelegate sendPluginResult:[CDVPluginResult resultWithStatus:CDVCommandStatus_ERROR messageAsString: @"Could not load image from provided URL"]
                                        callbackId:command.callbackId];
            
            return;
        }
        
        NSError *objectDetectorError = nil;
        MLKObjectDetector *objectDetector = [self createDetectorWithCustomModelPath:customModelPath
                                                                    multipleObjects:multipleObjects
                                                                    classifyObjects:classifyObjects
                                                                      detectionMode:detectionMode
                                                                              error:&objectDetectorError];
        if (objectDetector == nil) {
            NSString *errorMessage = objectDetectorError.localizedDescription ?: @"failed init MLKObjectDetector";
            [self sendPluginResultErrorMessage:errorMessage fromCommand:command];
            return;
        }
        
        NSError *err = nil;
        NSArray *objectsArray = [self recognizeObjectFromVisionImage:visionImage
                                                        withDetector:objectDetector
                                                     classifyObjects:classifyObjects
                                                     customModelPath:customModelPath
                                                          photoImage:photoImage
                                           detectedObjectImageData:detectedObjectImageData
                                                        encodingType:encodingType
                                              cameraResultTypeBase64:detectedImageResultType
                                                               error:&err];
        if (err || !objectsArray) {
            NSString *errorMessage = err.localizedDescription ?: @"no object was found";
            [self sendPluginResultErrorMessage:errorMessage fromCommand:command];
            return;
        }
        NSMutableDictionary *resultDictionary = [[NSMutableDictionary alloc] initWithDictionary:@{@"objects": objectsArray}];
        [self.commandDelegate sendPluginResult:[CDVPluginResult resultWithStatus:CDVCommandStatus_OK messageAsDictionary:resultDictionary]
                                    callbackId:command.callbackId];
    }];
}

- (void)startRealTimeObjectDetection:(CDVInvokedUrlCommand *)command {
    NSUInteger detectionMode;
    BOOL multipleObjects;
    BOOL classifyObjects;
    BOOL showObjectBoundingBox;
    
    BOOL frameImageData;
    NSUInteger frameImageResultType; // CameraResultType
    NSUInteger delay; // msec
    NSUInteger encodingType; // EncodingType
    NSUInteger cameraDirection; // CameraDirection
    BOOL detectedObjectImageData; // include base64 of face from area of green rectangle
    
    BOOL argsAreValid = [self getUIntArgumentOfCommand: command atIndex:0 to:&detectionMode]
                     && [self getBoolArgumentOfCommand: command atIndex:1 to:&multipleObjects]
                     && [self getBoolArgumentOfCommand: command atIndex:2 to:&classifyObjects]
                     && [self getBoolArgumentOfCommand: command atIndex:4 to:&showObjectBoundingBox]
                     && [self getBoolArgumentOfCommand: command atIndex:5 to:&frameImageData]
                     && [self getUIntArgumentOfCommand:command atIndex:6 withMinValue:0 andMaxValue:1 to:&frameImageResultType]
                     && [self getUIntArgumentOfCommand: command atIndex:7 withMinValue:0 to:&delay]
                     && [self getUIntArgumentOfCommand:command atIndex:8 withMinValue:0 andMaxValue:1 to:&encodingType]
                     && [self getUIntArgumentOfCommand:command atIndex:9 withMinValue:0 andMaxValue:1 to:&cameraDirection]
                     &&  [self getBoolArgumentOfCommand: command atIndex:10 to:&detectedObjectImageData];
    
    if (!argsAreValid) {
        [self sendPluginResultErrorMessage:@"Invalid arguments" fromCommand:command];
        return;
    }
    
    NSString *customModelUrl = [command argumentAtIndex:3];
    NSString *customModelPath = nil;
    
    if ([customModelUrl isKindOfClass:[NSString class]]) {
        customModelPath = [[NSURL URLWithString:customModelUrl] path];
    }
    
    NSError *objectDetectorError = nil;
    MLKObjectDetector *objectDetector = [self createDetectorWithCustomModelPath:customModelPath
                                                                multipleObjects:multipleObjects
                                                                classifyObjects:classifyObjects
                                                                  detectionMode:detectionMode
                                                                          error:&objectDetectorError];
    if (objectDetector == nil) {
        NSString *errorMessage = objectDetectorError.localizedDescription ?: @"failed init MLKObjectDetector";
        [self sendPluginResultErrorMessage:errorMessage fromCommand:command];
        return;
    }
    
    APRMLODBaseCameraClosableViewController *cameraVC = [[APRMLODBaseCameraClosableViewController alloc] init];
    __block UIView *overlayFaceRectangles = nil;
    
    __weak __typeof__(self) weakSelf = self;
    __block __weak APRMLODBaseCameraClosableViewController *weakCameraVC = cameraVC;
    cameraVC.onCaptureOutputSampleBufferFromConnection = ^(AVCaptureOutput * output, CMSampleBufferRef sampleBuffer, AVCaptureConnection * connection) {
        __typeof__(self) strongSelf = weakSelf;
        APRMLODBaseCameraClosableViewController *cameraVC = weakCameraVC;
        if (strongSelf == nil || cameraVC == nil) {
            return;
        }
        
        MLKVisionImage *visionImage = [[MLKVisionImage alloc] initWithBuffer:sampleBuffer];
        UIImageOrientation imageOrientation = [cameraVC orientationOfPhotoImage];
        visionImage.orientation = imageOrientation;
        
        UIImage *photoImage = nil;
        if (frameImageData == YES || detectedObjectImageData == YES) {
            photoImage = [UIImage alloc];
            photoImage = [self getImageWithSampleBuffer:sampleBuffer orientation:imageOrientation];
        }
        
        NSError *err = nil;
        NSArray<MLKObject *> *mlObjects = [objectDetector resultsInImage:visionImage error:&err];
        NSArray *objectsArray = [self parseMlObjects:mlObjects
                                        withDetector:objectDetector
                                     classifyObjects:classifyObjects
                                     customModelPath:customModelPath
                                          photoImage:photoImage
                           detectedObjectImageData:detectedObjectImageData
                                        encodingType:encodingType
                              cameraResultTypeBase64:frameImageResultType
                                               error:&err];
        
        // remove previous objects bounding rectangles
        if (overlayFaceRectangles != nil) {
            dispatch_async(dispatch_get_main_queue(), ^{
                [[overlayFaceRectangles subviews] makeObjectsPerformSelector:@selector(removeFromSuperview)];
            });
        }
        
        if (err) {
            NSString *errorMessage = err.localizedDescription;
            [self sendPluginResultErrorMessage:errorMessage fromCommand:command];
            return;
        }
        else if ([objectsArray count] > 0) {
            if (showObjectBoundingBox == true) {
                CVImageBufferRef imageBuffer = CMSampleBufferGetImageBuffer(sampleBuffer);
                CGFloat imageWidth = CVPixelBufferGetWidth(imageBuffer);
                CGFloat imageHeight = CVPixelBufferGetHeight(imageBuffer);
                
                dispatch_async(dispatch_get_main_queue(), ^{
                    // setup overlay view once
                    if (overlayFaceRectangles == nil) {
                        overlayFaceRectangles = [[UIView alloc] init];
                        [cameraVC.view insertSubview:overlayFaceRectangles belowSubview:cameraVC.stopButton];
                        [self fillSuperviewFrameForView: overlayFaceRectangles];
                    }
                    
                    // show objects bounding rectangles
                    for (MLKObject *object in mlObjects) {
                        CGRect normalizedRect = CGRectMake(object.frame.origin.x / imageWidth,
                                                           object.frame.origin.y / imageHeight,
                                                           object.frame.size.width / imageWidth,
                                                           object.frame.size.height / imageHeight);
                        CGRect standardizedRect = CGRectStandardize([cameraVC.previewLayer rectForMetadataOutputRectOfInterest:normalizedRect]);
                        [self addHollowRectangle:standardizedRect
                                                      toView:overlayFaceRectangles
                                                       color:UIColor.greenColor];
                    }
                });
            }
            NSMutableDictionary *resultDictionary = [[NSMutableDictionary alloc] initWithDictionary:@{@"objects": objectsArray}];
            
            if (frameImageData == YES) {
                NSString *photoBase64 = [APRMLODImageEncoder encodeToStringPhoto:photoImage encodingType:encodingType cameraResultTypeBase64:frameImageResultType];
                if (photoBase64 != nil) {
                    resultDictionary[@"frameImage"] = photoBase64;
                }
            }
        
            //delay
            if ([cameraVC isDelayExpired] == NO) {
                return;
            }
            
            CDVPluginResult *pluginResult = [CDVPluginResult resultWithStatus:CDVCommandStatus_OK messageAsDictionary:resultDictionary];
            [pluginResult setKeepCallbackAsBool:YES];
            [strongSelf sendPluginResult:pluginResult fromCommand:command];
        }
    };
    cameraVC.closeCallback = ^{
        [weakSelf.viewController dismissViewControllerAnimated:YES completion:nil];
    };
    cameraVC.delayMiliseconds = [NSNumber numberWithUnsignedInteger:delay];
    cameraVC.modalPresentationStyle = UIModalPresentationFullScreen;
    cameraVC.cameraPosition = cameraDirection == CameraDirectionBack ? AVCaptureDevicePositionBack : AVCaptureDevicePositionFront;
    
    [self.viewController presentViewController:cameraVC animated:YES completion:nil];
}

- (void)stopRealTimeObjectDetection:(CDVInvokedUrlCommand *)command {
    __weak __typeof__(self) weakSelf = self;
    [self.viewController dismissViewControllerAnimated:YES completion:^{
        [weakSelf sendPluginResultOkFromCommand:command];
    }];
}

#pragma mark - Private Functions

- (MLKObjectDetector *)createDetectorWithCustomModelPath:(NSString *)customModelPath multipleObjects:(BOOL)multipleObjects classifyObjects:(BOOL)classifyObjects detectionMode:(NSUInteger)detectionMode error:(NSError **)error {
    MLKCommonObjectDetectorOptions *options = nil;
    
    if (customModelPath != nil) {
        @try
        {
            MLKLocalModel *localModel = [[MLKLocalModel alloc] initWithPath:customModelPath];
            MLKCustomObjectDetectorOptions *customOptions = [[MLKCustomObjectDetectorOptions alloc] initWithLocalModel:localModel];
            
            // TODO: make configurable for custom models
            customOptions.maxPerObjectLabelCount = 5;
            customOptions.classificationConfidenceThreshold = @(0.5);
            options = customOptions;
        }
        @catch(NSException *exception) {
            *error = [NSError errorWithDomain:exception.name code:0 userInfo:@{
                NSLocalizedDescriptionKey: exception.description,
                NSUnderlyingErrorKey: exception,
                NSDebugDescriptionErrorKey: exception.userInfo ?: @{ },
                NSLocalizedFailureReasonErrorKey: (exception.reason ?: @"???") }
            ];
            return nil;
        }
    }
    else {
        options = [[MLKObjectDetectorOptions alloc] init];
    }
    
    options.detectorMode = detectionMode == DetectionMode_SINGLE_IMAGE ? MLKObjectDetectorModeSingleImage : MLKObjectDetectorModeStream;
    options.shouldEnableMultipleObjects = multipleObjects;
    options.shouldEnableClassification = classifyObjects;
    
    MLKObjectDetector *objectDetector = [MLKObjectDetector objectDetectorWithOptions:options];
    return objectDetector;
}

- (NSArray<MLKObject *> *)recognizeObjectFromVisionImage:(MLKVisionImage *)visionImage
                                            withDetector:(MLKObjectDetector *)objectDetector
                                         classifyObjects:(BOOL)classifyObjects
                                         customModelPath:(NSString *)customModelPath
                                              photoImage:(UIImage *)photoImage
                               detectedObjectImageData:(BOOL)detectedObjectImageData
                                            encodingType:(NSUInteger)encodingType
                                  cameraResultTypeBase64:(NSUInteger)detectedImageResultType
                                                   error:(NSError **)error
{
    NSArray<MLKObject *> *objects = [objectDetector resultsInImage:visionImage error:error];
    return [self parseMlObjects:objects
                   withDetector:objectDetector
                classifyObjects:classifyObjects
                customModelPath:customModelPath
                     photoImage:photoImage
      detectedObjectImageData:detectedObjectImageData
                   encodingType:encodingType
         cameraResultTypeBase64:detectedImageResultType
                          error:error];
}

- (NSArray * _Nullable)parseMlObjects:(NSArray<MLKObject *> *)objects
                         withDetector:(MLKObjectDetector *)objectDetector
                      classifyObjects:(BOOL)classifyObjects
                      customModelPath:(NSString *)customModelPath
                           photoImage:(UIImage *)photoImage
            detectedObjectImageData:(BOOL)detectedObjectImageData
                         encodingType:(NSUInteger)encodingType
               cameraResultTypeBase64:(NSUInteger)detectedImageResultType
                                error:(NSError **)error
{
    if (objects == nil) {
        return nil;
    }
    
    NSMutableArray *objectsArray = [NSMutableArray array];
    
    NSDictionary *categoryCodesMapping = @{
        MLKDetectedObjectLabelFashionGood: [NSNumber numberWithInt:ObjectCategory_FASHION_GOOD],
        MLKDetectedObjectLabelHomeGood:    [NSNumber numberWithInt:ObjectCategory_HOME_GOOD],
        MLKDetectedObjectLabelFood:        [NSNumber numberWithInt:ObjectCategoty_FOOD],
        MLKDetectedObjectLabelPlace:       [NSNumber numberWithInt:ObjectCategory_PLACE],
        MLKDetectedObjectLabelPlant:       [NSNumber numberWithInt:ObjectCategory_PLANT]
    };
    
    for (MLKObject *object in objects) {
        NSMutableDictionary *objectDictionary = [NSMutableDictionary dictionary];
        
        [objectDictionary setValue:[self convertRect:object.frame] forKey:@"boundingBox"];
        
        if (classifyObjects) {
            NSMutableArray *labelsArray = [NSMutableArray array];
            
            for (MLKObjectLabel *label in object.labels) {
                NSNumber *confidence = [NSNumber numberWithFloat:label.confidence];
                if (customModelPath == nil) {
                    // Use numeric category codes for default model
                    
                    NSNumber *categoryCode = [categoryCodesMapping valueForKey:label.text];
                    if (categoryCode) {
                        [labelsArray addObject:@{@"category": categoryCode,
                                                 @"confidence": confidence}];
                    }
                }
                else {
                    // Use label names for custom models
                    
                    [labelsArray addObject:@{@"category": label.text,
                                             @"confidence": confidence}];
                }

            }
            
            [objectDictionary setValue:labelsArray forKey:@"labels"];
        }
        if (detectedObjectImageData == YES) {
            UIImage *croppedPhoto = [self getCroppedImageFromImage: photoImage toRect:object.frame];
            NSString *croppedPhotoBase64 = [APRMLODImageEncoder encodeToStringPhoto:croppedPhoto encodingType:encodingType cameraResultTypeBase64:detectedImageResultType];
            if (croppedPhotoBase64 != nil) {
                objectDictionary[@"objectImage"] = croppedPhotoBase64;
            }
        }
        [objectsArray addObject:objectDictionary];
    }
    return objectsArray;
}

- (void)fillSuperviewFrameForView: (UIView*)view {
    if (view.superview == nil) {
        return;
    }
    view.frame = view.superview.bounds;
    view.autoresizingMask = UIViewAutoresizingFlexibleWidth | UIViewAutoresizingFlexibleHeight;
}

- (UIImage *)getCroppedImageFromImage:(UIImage*)image toRect:(CGRect)rect {
    CGImageRef imageRef = CGImageCreateWithImageInRect([image CGImage], rect);
    UIImage *cropped = [UIImage imageWithCGImage:imageRef scale:1 orientation:image.imageOrientation];
    CGImageRelease(imageRef);
    
    return cropped;
}

- (UIImage * _Nullable)getImageWithBase64String:(NSString *)base64String {
    UIImage *result = [UIImage alloc];
    NSData *imageData = [[NSData alloc] initWithBase64EncodedString:base64String  options:0];
    result = [result initWithData:imageData];
    return result;
}

- (UIImage * _Nullable)getImageWithUrlString:(NSString *)urlString {
    UIImage *result = [UIImage alloc];
    NSData *imageData = [NSData dataWithContentsOfURL:[NSURL URLWithString:urlString]];
    result = [result initWithData:imageData];
    return result;
}

- (UIImage*)getImageWithSampleBuffer:(CMSampleBufferRef)sampleBuffer orientation:(UIImageOrientation)orientation {
    CVImageBufferRef imageBuffer = CMSampleBufferGetImageBuffer(sampleBuffer);
    
    CIImage *ciImage = [CIImage imageWithCVPixelBuffer:imageBuffer];
    CIContext *temporaryContext = [CIContext contextWithOptions:nil];
    CGImageRef videoImage = [temporaryContext
                             createCGImage:ciImage
                             fromRect:CGRectMake(0, 0,
                                                 CVPixelBufferGetWidth(imageBuffer),
                                                 CVPixelBufferGetHeight(imageBuffer))];
    
    UIImage *image = [UIImage imageWithCGImage:videoImage
                  scale:1
                  orientation:orientation];
    CGImageRelease(videoImage);

    return (image);
}

- (NSDictionary*) convertRect:(CGRect)rect
{
    NSMutableDictionary* dict = [NSMutableDictionary new];
    [dict setObject:[NSNumber numberWithFloat:(float)rect.origin.x] forKey:@"left"];
    [dict setObject:[NSNumber numberWithFloat:(float)(rect.origin.x + rect.size.width)] forKey:@"right"];
    [dict setObject:[NSNumber numberWithFloat:(float)rect.origin.y] forKey:@"top"];
    [dict setObject:[NSNumber numberWithFloat:(float)(rect.origin.y + rect.size.height)] forKey:@"bottom"];
    return dict;
}

- (BOOL)getStringArumentOfCommand:(CDVInvokedUrlCommand *)command atIndex:(NSUInteger)index to:(NSString ** _Nullable)result
{
    if (result == nil) {
        return NO;
    }
    *result = [command argumentAtIndex:index withDefault:nil andClass:[NSString class]];
    return *result != nil;
}

- (BOOL)getBoolArgumentOfCommand:(CDVInvokedUrlCommand *)command atIndex:(NSUInteger)index to:(BOOL * _Nonnull) result
{
    NSNumber* value = [command argumentAtIndex:index withDefault:nil andClass:[NSNumber class]];
    if (!value) {
        return NO;
    }
    
    *result = value.boolValue;
    return YES;
}

- (BOOL)getUIntArgumentOfCommand:(CDVInvokedUrlCommand *)command atIndex:(NSUInteger)index to:(NSUInteger * _Nonnull)result
{
    NSNumber* value = [command argumentAtIndex:index withDefault:nil andClass:[NSNumber class]];
    if (!value) {
        return NO;
    }
    
    *result = value.unsignedIntegerValue;
    return YES;
}

- (BOOL)getUIntArgumentOfCommand:(CDVInvokedUrlCommand *)command atIndex:(NSUInteger)index withMinValue:(NSUInteger)minValue andMaxValue: (NSUInteger)maxValue to:(NSUInteger * _Nonnull)result
{
    NSNumber* value = [command argumentAtIndex:index withDefault:nil andClass:[NSNumber class]];
    if (!value || value.unsignedIntegerValue < minValue || value.unsignedIntegerValue > maxValue) {
        return NO;
    }
    
    *result = value.unsignedIntegerValue;
    return YES;
}

- (BOOL)getUIntArgumentOfCommand:(CDVInvokedUrlCommand *)command atIndex:(NSUInteger)index withMinValue:(NSUInteger)minValue to:(NSUInteger * _Nonnull)result {
    return [self getUIntArgumentOfCommand: command atIndex:index withMinValue:minValue andMaxValue:NSUIntegerMax to:result];
}

- (UIView *)addHollowRectangle:(CGRect)rectangle toView:(UIView *)view color:(UIColor *)color {
    UIView *rectangleView = [[UIView alloc] initWithFrame:rectangle];
    rectangleView.layer.cornerRadius = 10.0;
    rectangleView.layer.borderWidth = 2;
    rectangleView.layer.borderColor = color.CGColor;
    [view addSubview:rectangleView];
    return rectangleView;
}

@end
