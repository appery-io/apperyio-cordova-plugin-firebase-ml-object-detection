//
//  APRMLPlugin+PoseDetectorOptions.h
//  ML_Kit_Demo_Dev
//
//  Created by Yurii Samoienko on 02.08.2022.
//

#ifndef APRMLPlugin_PoseDetectorOptions_h
#define APRMLPlugin_PoseDetectorOptions_h

enum DetectionMode {
    DetectionMode_STREAM = 1,
    DetectionMode_SINGLE_IMAGE = 2
};

enum CameraDirection {
    CameraDirectionBack = 0,// Use the back-facing camera
    CameraDirectionFront = 1// Use the front-facing camera
};

enum CameraResultType {
    CameraResultTypeBase64 = 0, // <image_base64>
    CameraResultTypeDataUrl = 1 // base64 with mime info: data:image/png;base64,<image_base64>
};

enum EncodingType {
    EncodingTypeJPEG = 0,// Return JPEG encoded image
    EncodingTypePNG = 1// Return PNG encoded image
};

#endif /* APRMLPlugin_PoseDetectorOptions_h */
