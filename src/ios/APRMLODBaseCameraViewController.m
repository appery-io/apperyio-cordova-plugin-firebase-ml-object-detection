
#import "APRMLODBaseCameraViewController.h"
#import "APRMLODRealDeviceOrientationObserver.h"

static NSString *const videoDataOutputQueueLabel = @"com.apperyio.VideoDataOutputQueue";

@interface APRMLODBaseCameraViewController() 

@property (nonatomic) AVCaptureSession *captureSession;
@property (nonatomic) AVCaptureDevice *currentCaptureDevice;
@property (nonatomic) NSInteger framerateLimit;
@property (nonatomic) APRMLODRealDeviceOrientationObserver *orientationObserver;

@end

@implementation APRMLODBaseCameraViewController

- (instancetype)init {
    self = [super init];
    if (self != nil) {
//        [self postInit]; disabled because is somehow called in initWithNibName()
    }
    return self;
}

- (instancetype)initWithCoder:(NSCoder *)coder {
    self = [super initWithCoder:coder];
    if (self != nil) {
        [self postInit];
    }
    return self;
}

- (instancetype)initWithNibName:(NSString *)nibNameOrNil bundle:(NSBundle *)nibBundleOrNil {
    self = [super initWithNibName:nibNameOrNil bundle:nibBundleOrNil];
    if (self != nil) {
        [self postInit];
    }
    return self;
}

- (void)postInit {
    self.cameraPosition = AVCaptureDevicePositionBack;
    self.framerateLimit = 30; //valid values: 30...60
    self.orientationObserver = [[APRMLODRealDeviceOrientationObserver alloc] init];
}


- (UIImageOrientation)realCameraOrientationInSpace {
    UIDeviceOrientation deviceOrientation = self.orientationObserver.orientation;
    UIImageOrientation result = [self orientationOfPhotoImage:deviceOrientation];
    return result;
}

- (NSNumber *)currentCaptureMaxFramerate {
    return [NSNumber numberWithInteger:self.framerateLimit]; // any idea how to get real framerate value programmatically?
}

- (void)viewDidLoad {
    [super viewDidLoad];
    
    self.captureSession = [[AVCaptureSession alloc] init];
    self.previewLayer = [AVCaptureVideoPreviewLayer layerWithSession:self.captureSession];
    self.previewLayer.videoGravity = AVLayerVideoGravityResizeAspectFill;

    [self.view.layer addSublayer:self.previewLayer];
    [self setUpCaptureSessionOutput];
    [self setUpCaptureSessionInput];
}

- (void)viewDidAppear:(BOOL)animated {
    [super viewDidAppear:animated];
    [self startSession];
    [self onOrientationChanged];
}

- (void)viewDidDisappear:(BOOL)animated {
    [super viewDidDisappear:animated];
    [self stopSession];
}

- (void)viewDidLayoutSubviews {
    [super viewDidLayoutSubviews];
    self.previewLayer.frame = self.view.frame;
}

- (void)startSession {
    [self.captureSession startRunning];
    [self.currentCaptureDevice lockForConfiguration:nil];
    [self.currentCaptureDevice setActiveVideoMaxFrameDuration:CMTimeMake(1, (int32_t)self.framerateLimit)];
    [self.currentCaptureDevice unlockForConfiguration];
}

- (void)traitCollectionDidChange:(UITraitCollection *)previousTraitCollection {
    [super traitCollectionDidChange:previousTraitCollection];
    [self onOrientationChanged];
}

- (void)stopSession {
    [self.captureSession stopRunning];
}

- (AVCaptureDevice *)captureDeviceForPosition:(AVCaptureDevicePosition)position {
    AVCaptureDevice *result = nil;
    
    // lets get all available camera types
    NSMutableArray *deviceTypes = [NSMutableArray arrayWithArray:@[
        AVCaptureDeviceTypeBuiltInWideAngleCamera,
        AVCaptureDeviceTypeBuiltInTelephotoCamera,
        AVCaptureDeviceTypeBuiltInDualCamera,
    ]];
    if (@available(iOS 13.0, *)) {
        [deviceTypes addObjectsFromArray:@[
            AVCaptureDeviceTypeBuiltInTripleCamera,
            AVCaptureDeviceTypeBuiltInDualWideCamera,
            AVCaptureDeviceTypeBuiltInTrueDepthCamera,
            AVCaptureDeviceTypeBuiltInUltraWideCamera,
        ]];
    }
    if (@available(iOS 15.4, *)) {
        [deviceTypes addObjectsFromArray:@[
            AVCaptureDeviceTypeBuiltInLiDARDepthCamera,
        ]];
    }
    // we try to get any off available cameras, just in case
    for (id deviceType in deviceTypes) {
        AVCaptureDeviceDiscoverySession *discoverySession = [AVCaptureDeviceDiscoverySession
                                                             discoverySessionWithDeviceTypes:@[deviceType]
                                                             mediaType:AVMediaTypeVideo
                                                             position:AVCaptureDevicePositionUnspecified];
        for (AVCaptureDevice *device in discoverySession.devices) {
            if (device.position == position) {
                result = device;
                break;
            }
        }
        if (result != nil) {
            break;
        }
    }
    
    return result;
}

- (void)setUpCaptureSessionInput {
    AVCaptureDevice *device = [self captureDeviceForPosition:self.cameraPosition];
    if (device == nil) {
        //todo: log, save error to return
        return;
    }
    
    [self.captureSession beginConfiguration];
    
    NSArray<AVCaptureInput *> *currentInputs = self.captureSession.inputs;
    for (AVCaptureInput *input in currentInputs) {
        [self.captureSession removeInput:input];
    }
    
    NSError *error;
    AVCaptureDeviceInput *input = [AVCaptureDeviceInput deviceInputWithDevice:device
                                                                        error:&error];
    if (error == nil) {
        if ([self.captureSession canAddInput:input]) {
            [self.captureSession addInput:input];
        }
        else {
            //todo: log, save error to return
        }
    }
    else {
        //todo: log, save error to return
    }
    
    [self.captureSession commitConfiguration];
    self.currentCaptureDevice = device;
}

- (void)setUpCaptureSessionOutput {
    [self.captureSession beginConfiguration];
    
    self.captureSession.sessionPreset = AVCaptureSessionPresetMedium;
    
    AVCaptureVideoDataOutput *output = [[AVCaptureVideoDataOutput alloc] init];
    output.videoSettings = @{
      (id)kCVPixelBufferPixelFormatTypeKey : [NSNumber numberWithUnsignedInt:kCVPixelFormatType_32BGRA]
    };
    output.alwaysDiscardsLateVideoFrames = YES;
    
    dispatch_queue_t outputQueue = dispatch_queue_create(videoDataOutputQueueLabel.UTF8String, nil);
    [output setSampleBufferDelegate:self queue:outputQueue];
    
    if ([self.captureSession canAddOutput:output]) {
        [self.captureSession addOutput:output];
    }
    else {
        //todo: log, save error to return
    }
    
    [self.captureSession commitConfiguration];
}

// - MARK: AVCaptureVideoDataOutputSampleBufferDelegate

- (void)captureOutput:(AVCaptureOutput *)output didOutputSampleBuffer:(CMSampleBufferRef)sampleBuffer fromConnection:(AVCaptureConnection *)connection {
    //override in child classes
    
    if (self.onCaptureOutputSampleBufferFromConnection != nil) {
        self.onCaptureOutputSampleBufferFromConnection(output, sampleBuffer, connection);
    }
}

- (UIImageOrientation)orientationOfPhotoImage {
    UIDeviceOrientation deviceOrientation = UIDevice.currentDevice.orientation;
    UIImageOrientation result = [self orientationOfPhotoImage:deviceOrientation];
    return result;
}

- (UIImageOrientation)orientationOfPhotoImage:(UIDeviceOrientation)deviceOrientation {
    AVCaptureDevicePosition cameraPosition = self.cameraPosition;
    UIImageOrientation result;
    switch (deviceOrientation) {
        case UIDeviceOrientationPortrait:
            result = cameraPosition == AVCaptureDevicePositionFront ? UIImageOrientationLeftMirrored : UIImageOrientationRight;
            break;
        case UIDeviceOrientationLandscapeLeft:
            result = cameraPosition == AVCaptureDevicePositionFront ? UIImageOrientationDownMirrored : UIImageOrientationUp;
            break;
        case UIDeviceOrientationPortraitUpsideDown:
            result = cameraPosition == AVCaptureDevicePositionFront ? UIImageOrientationRightMirrored : UIImageOrientationLeft;
            break;
        case UIDeviceOrientationLandscapeRight:
            result = cameraPosition == AVCaptureDevicePositionFront ? UIImageOrientationUpMirrored : UIImageOrientationDown;
            break;
        case UIDeviceOrientationUnknown:
        case UIDeviceOrientationFaceUp:
        case UIDeviceOrientationFaceDown:
            result = UIImageOrientationUp;
            break;
    }
    return result;
}

#pragma mark - Private Functions

- (void)onOrientationChanged {
    // fix camera preview orientation
    UIDeviceOrientation orientation = [[UIDevice currentDevice] orientation];
    AVCaptureVideoOrientation videoOrientation;
    switch (orientation) {
        case UIInterfaceOrientationPortrait:
            videoOrientation = AVCaptureVideoOrientationPortrait;
            break;
        case UIInterfaceOrientationLandscapeRight:
            videoOrientation = AVCaptureVideoOrientationLandscapeRight;
            break;
        case UIInterfaceOrientationLandscapeLeft:
            videoOrientation = AVCaptureVideoOrientationLandscapeLeft;
            break;
        case UIInterfaceOrientationPortraitUpsideDown: // upside down isn't supported by Demo App
            videoOrientation = AVCaptureVideoOrientationPortraitUpsideDown;
            break;
        default:
            videoOrientation = AVCaptureVideoOrientationPortrait;
            break;
    }
    AVCaptureVideoPreviewLayer *previewLayer = self.previewLayer;
    previewLayer.connection.videoOrientation = videoOrientation;
}

@end
