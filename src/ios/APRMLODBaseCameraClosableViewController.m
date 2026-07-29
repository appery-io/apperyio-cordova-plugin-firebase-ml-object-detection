//
//  APRMLBaseCameraClosableViewController.m
//  ML_Kit_Demo_Dev
//
//  Created by Yurii Samoienko on 15.07.2022.
//

#import "APRMLODBaseCameraClosableViewController.h"

@interface APRMLODBaseCameraClosableViewController ()

@property (nonatomic, nullable) NSNumber *numberOfFramesToSkip; // inited in viewDidLoad
@property (nonatomic) NSInteger framesToSkipCounter;
@property (nonatomic) BOOL delayExpired;

@end

@implementation APRMLODBaseCameraClosableViewController

- (void)viewDidLoad {
    [super viewDidLoad];
    
    self.stopButton = [[UIButton alloc] init];
    self.stopButton.backgroundColor = [UIColor whiteColor];
    self.stopButton.layer.cornerRadius = 20.0;
    self.stopButton.contentEdgeInsets = UIEdgeInsetsMake(10.0f, 30.0f, 10.0f, 30.0f);
    [self.stopButton setTitleColor:[UIColor blackColor] forState:UIControlStateNormal];
    [self.stopButton setTitleColor:[UIColor grayColor] forState:UIControlStateHighlighted];
    [self.stopButton setTitle:@"Close" forState: UIControlStateNormal];
    self.stopButton.translatesAutoresizingMaskIntoConstraints = NO;
    
    [self.stopButton addTarget:self action:@selector(stopButtonClicked) forControlEvents:UIControlEventTouchUpInside];
    
    [self.view addSubview:self.stopButton];
    
    NSArray<NSLayoutConstraint*>* constraints = @[
        [_stopButton.centerXAnchor constraintEqualToAnchor:self.view.centerXAnchor],
        [_stopButton.bottomAnchor constraintEqualToAnchor:self.view.bottomAnchor constant:-30]
    ];
    
    [NSLayoutConstraint activateConstraints:constraints];
}

- (void)setDelayMiliseconds:(NSNumber *)value {
    _delayMiliseconds = value;
    NSNumber *currentCaptureMaxFramerate = [self currentCaptureMaxFramerate];
    if (currentCaptureMaxFramerate != nil) {
        self.numberOfFramesToSkip = [NSNumber numberWithFloat:[self.delayMiliseconds floatValue]/1000 * [currentCaptureMaxFramerate floatValue]];
        self.framesToSkipCounter = [self.numberOfFramesToSkip intValue];
    }
}

- (void)captureOutput:(AVCaptureOutput *)output didOutputSampleBuffer:(CMSampleBufferRef)sampleBuffer fromConnection:(AVCaptureConnection *)connection {
    [super captureOutput:output didOutputSampleBuffer:sampleBuffer fromConnection:connection];
    
    if (self.numberOfFramesToSkip != nil) {
        self.delayExpired = NO;
        if (self.framesToSkipCounter > 1) {
            self.framesToSkipCounter--;
        } else {
            self.delayExpired = YES;
            self.framesToSkipCounter = [self.numberOfFramesToSkip intValue];
        }
    }
    
    if (self.onCaptureOutputSampleBufferFromConnection != nil) {
        self.onCaptureOutputSampleBufferFromConnection(output, sampleBuffer, connection);
    }
}

- (BOOL)isDelayExpired {
    return _delayExpired;
}

#pragma mark - Private Functions

- (void)stopButtonClicked {
    if (self.closeCallback != nil) {
        self.closeCallback();
    }
}

@end
