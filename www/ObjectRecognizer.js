var PLUGIN_NAME = 'ApperyioMLCordovaPluginObjectDetection';

var argscheck = require('cordova/argscheck');
var exec = require('cordova/exec');

var ObjectDetectorOptions = require('./ObjectDetectorOptions');
var objectRecognizerExport = {};
for (var key in ObjectDetectorOptions) {
    objectRecognizerExport[key] = ObjectDetectorOptions[key];
}

/**
 * Optional parameters to customize the object detector.
 *
 * @property {module:ObjectDetectorOptions.DetectionMode} [detectionMode=STREAM_MODE]
 * @property {boolean} [multipleObjects=false] - Whether to detect and track up to five objects or only the most prominent object.
 * @property {boolean} [classifyObjects=false] - Whether or not to classify detected objects into coarse categories.
 *                                               When enabled, the object detector classifies objects into the following categories:
 *                                               fashion goods, food, home goods, places, plants, and unknown.
 *
 */
objectRecognizerExport.recognizeObject = function (imageUrlOrContent, successCallback, errorCallback, options) {
    argscheck.checkArgs('SFFO', 'ObjectRecognizer.recognizeObject', arguments);
    options = options || {};

    var getValue = argscheck.getValue;
    var detectionMode = getValue(options.detectionMode, ObjectDetectorOptions.DetectionMode.STREAM);
    var multipleObjects = getValue(options.multipleObjects, false);
    var classifyObjects = getValue(options.classifyObjects, false);
    var customModel = getValue(options.customModel, null);
    var useBase64 = getValue(options.useBase64, false);
	var detectedObjectImageData = getValue(options.detectedObjectImageData, true);	
	var encodingType = getValue(options.encodingType, ObjectDetectorOptions.EncodingType.JPEG);
	var detectedObjectImageResultType = getValue(options.detectedObjectImageResultType, ObjectDetectorOptions.CameraResultType.BASE64_STRING);
	
    var args = [imageUrlOrContent, detectionMode, multipleObjects, classifyObjects, customModel, useBase64, detectedObjectImageData, encodingType, detectedObjectImageResultType];
    exec(successCallback, errorCallback, PLUGIN_NAME, 'recognizeObject', args);
};


objectRecognizerExport.startRealTimeDetection = function (successCallback, errorCallback, options) {
    argscheck.checkArgs('FFO', 'ObjectRecognizer.startRealTimeDetection', arguments);
    options = options || {};

    var getValue = argscheck.getValue;
    var detectionMode = getValue(options.detectionMode, ObjectDetectorOptions.DetectionMode.STREAM);
    var multipleObjects = getValue(options.multipleObjects, false);
    var classifyObjects = getValue(options.classifyObjects, false);
    var customModel = getValue(options.customModel, null);
    var showObjectBoundingBox = getValue(options.showObjectBoundingBox, true);
	
	var frameImageData = getValue(options.frameImageData, true);
	var frameImageResultType = getValue(options.frameImageResultType, ObjectDetectorOptions.CameraResultType.BASE64_STRING);
	var delay = getValue(options.delay, 500);
	var encodingType = getValue(options.encodingType, ObjectDetectorOptions.EncodingType.JPEG);
	var cameraDirection = getValue(options.cameraDirection, ObjectDetectorOptions.CameraDirection.BACK);	
	var detectedObjectImageData = getValue(options.detectedObjectImageData, true);	

    var args = [detectionMode, multipleObjects, classifyObjects, customModel, showObjectBoundingBox, frameImageData, frameImageResultType, delay, encodingType, cameraDirection, detectedObjectImageData];
    exec(successCallback, errorCallback, PLUGIN_NAME, 'startRealTimeObjectDetection', args);
};

objectRecognizerExport.stopRealTimeDetection = function (successCallback, errorCallback) {
    argscheck.checkArgs('FF', 'ObjectRecognizer.stopRealTimeDetection', arguments);

    exec(successCallback, errorCallback, PLUGIN_NAME, 'stopRealTimeObjectDetection', []);
};

module.exports = objectRecognizerExport;
