# CordovaMlPlugin 

## Objects recognition
#### ObjectRecognizer.recognizeObject

##### Parameters
- {string} filePath - path to image
- {function} success - callback function which takes a parameter data which will be invoked on success
- {function} error - callback function which takes a parameter err which will be invoked on failure
- {object} options - options for objects recognizer

##### Supported Options

| property            | value                                              | description                                                                                                            |
|---------------------|----------------------------------------------------|------------------------------------------------------------------------------------------------------------------------|
| detectionMode       | STREAM_MODE (default) / SINGLE_IMAGE_MODE          | In STREAM_MODE (default), the object detector runs with low latency, but might produce incomplete results (such as unspecified bounding boxes or category labels) on the first few invocations of the detector. Also, in STREAM_MODE, the detector assigns tracking IDs to objects, which you can use to track objects across frames. Use this mode when you want to track objects, or when low latency is important, such as when processing video streams in real time.|
|                     |                                                    | In SINGLE_IMAGE_MODE, the object detector waits until a detected object's bounding box and (if you enabled classification) category label are available before returning a result. As a consequence, detection latency is potentially higher. Also, in SINGLE_IMAGE_MODE, tracking IDs are not assigned. Use this mode if latency isn't critical and you don't want to deal with partial results.|
| multipleObjects     | false (default) / true                             | Whether to detect and track up to five objects or only the most prominent object (default).                             |
| classifyObjects     | false (default) / true                             | Whether or not to classify detected objects into coarse categories. When enabled, the object detector classifies objects into the following categories: fashion goods, food, home goods, places, plants, and unknown. |
| customModel  |                              | Custom model file name                                                                                   |
| useBase64  | false (default) / true                             | Whether or not filePath is a base64 encoded string.                                  |
| detectedObjectImageResultType  | CameraResultType.BASE64_STRING (default) / CameraResultType.DATA_URL | include detected object image as only base64 string or as full data url                                     |
| encodingType          | EncodingType.JPEG (default) / EncodingType.PNG     | format of output bject image base64                                                                                          |
| detectedObjectImageData | true (default) / false                             | return or not cropped object image data in base64 format depends on detectedObjectImageResultType option value for every detected object. |

Example: 
```
window.ApperyioMLCordovaPlugin.ObjectRecognizer.recognizeObject('filePath', successCallback, errorCallback, {
   detectionMode: ApperyioMLCordovaPlugin.ObjectRecognizer.ObjectDetectorOptions.DetectionMode.SINGLE_IMAGE,
   multipleObjects: true,
   classifyObjects: true,
   useBase64: true,
   detectedObjectImageResultType: ApperyioMLCordovaPlugin.ObjectRecognizer.ObjectDetectorOptions.EncodingType.DATA_URL,
   encodingType: ApperyioMLCordovaPlugin.ObjectRecognizer.ObjectDetectorOptions.EncodingType.PNG,
   detectedObjectImageData: true
})
```

##### Available Classification Values

| type                  	| value 	|
|-----------------------	|-------	|
| CATEGORY_UNKNOWN      	| 0     	|
| CATEGORY_HOME_GOOD    	| 1     	|
| CATEGORY_FASHION_GOOD 	| 2     	|
| CATEGORY_FOOD         	| 3     	|
| CATEGORY_PLACE        	| 4     	|
| CATEGORY_PLANT        	| 5     	|

Sample JSON callback: [object_recognition.json](json_callback_samples/object_recognition.json) 

#### ObjectRecognizer.startRealTimeDetection

##### Parameters
- {function} success - callback function which takes a parameter data which will be invoked on success
- {function} error - callback function which takes a parameter err which will be invoked on failure
- {object} options - options for objects recognizer

##### Supported Options

| property              | value                                              | description                                                                                                            |
|-----------------------|----------------------------------------------------|------------------------------------------------------------------------------------------------------------------------|
| detectionMode       | STREAM_MODE (default) / SINGLE_IMAGE_MODE          | In STREAM_MODE (default), the object detector runs with low latency, but might produce incomplete results (such as unspecified bounding boxes or category labels) on the first few invocations of the detector. Also, in STREAM_MODE, the detector assigns tracking IDs to objects, which you can use to track objects across frames. Use this mode when you want to track objects, or when low latency is important, such as when processing video streams in real time.|
|                     |                                                    | In SINGLE_IMAGE_MODE, the object detector waits until a detected object's bounding box and (if you enabled classification) category label are available before returning a result. As a consequence, detection latency is potentially higher. Also, in SINGLE_IMAGE_MODE, tracking IDs are not assigned. Use this mode if latency isn't critical and you don't want to deal with partial results.|
| multipleObjects     | false (default) / true                             | Whether to detect and track up to five objects or only the most prominent object (default).                             |
| classifyObjects     | false (default) / true                             | Whether or not to classify detected objects into coarse categories. When enabled, the object detector classifies objects into the following categories: fashion goods, food, home goods, places, plants, and unknown. |
| customModel  |                              | Custom model file name |
| showObjectBoundingBox |  true (default) / false                            | Whether or not to show rectangles around detected objects                                                              |
| frameImageData        | true (default) / false                             | Whether include base64 of captured photo or not                                                                        |
| frameImageResultType  | CameraResultType.BASE64_STRING (default) / CameraResultType.DATA_URL | include captured photo as only base64 string or as full data url                                     |
| encodingType          | EncodingType.JPEG (default) / EncodingType.PNG     | format of output photo base64                                                                                          |
| cameraDirection       | CameraDirection.BACK (default) / CameraDirection.FRONT | Use back or front camera of device during object detection                                                           |
| delay                 | 500 (default)                                      | Time interval in msec, for performing detection each interval value                                                    |
| detectedObjectImageData | true (default) / false                             | return or not cropped object image data in base64 format depends on frameImageResultType option value for every detected object. |

Example: 
```
window.ApperyioMLCordovaPlugin.ObjectRecognizer.startRealTimeDetection(successCallback, errorCallback, {
   detectionMode: ApperyioMLCordovaPlugin.ObjectRecognizer.ObjectDetectorOptions.DetectionMode.SINGLE_IMAGE,
   multipleObjects: true,
   classifyObjects: true,
   customModel: "custom_model.tflite",
   showObjectBoundingBox: true,
   frameImageData: true,
   frameImageResultType: ApperyioMLCordovaPlugin.ObjectRecognizer.ObjectDetectorOptions.CameraResultType.DATA_URL,
   encodingType: ApperyioMLCordovaPlugin.ObjectRecognizer.ObjectDetectorOptions.EncodingType.PNG,
   cameraDirection: ApperyioMLCordovaPlugin.ObjectRecognizer.ObjectDetectorOptions.CameraDirection.FRONT
   delay: 100,
   detectedObjectImageData: true
})
```

#### ObjectRecognizer.stopRealTimeDetection

##### Parameters
{function} success - callback function which takes a parameter data which will be invoked on success
{function} error - callback function which takes a parameter err which will be invoked on failure 

Example: 
```
window.ApperyioMLCordovaPlugin.ObjectRecognizer.stopRealTimeDetection(successCallback, errorCallback)
```
