/**
 * @module ObjectDetectorOptions
 */
module.exports = {
    /**
     * @description
     *
     * In STREAM_MODE (default), the object detector runs with low latency, but might produce incomplete results
     * (such as unspecified bounding boxes or category labels) on the first few invocations of the detector.
     * Also, in STREAM_MODE, the detector assigns tracking IDs to objects, which you can use to track objects across frames.
     * Use this mode when you want to track objects, or when low latency is important, such as when processing video streams in real time.
     *
     * In SINGLE_IMAGE_MODE, the object detector waits until a detected object's bounding box
     * and (if you enabled classification) category label are available before returning a result.
     * As a consequence, detection latency is potentially higher.
     * Also, in SINGLE_IMAGE_MODE, tracking IDs are not assigned.
     * Use this mode if latency isn't critical and you don't want to deal with partial results.
     *
     * @enum {number}
     */
    DetectionMode: {
        STREAM: 1,
        SINGLE_IMAGE: 2
    },	
    /**
     * @description
     * Frame image data encoding type
     *
     * @enum {number}
     */	
	EncodingType: {
		JPEG : 0,// Return JPEG encoded image
		PNG : 1// Return PNG encoded image
	},
    /**
     * 
     * @enum {number}
     */
	CameraDirection: {
		BACK : 0,// Use the back-facing camera
		FRONT : 1// Use the front-facing camera
	},
	
	CameraResultType: {
		BASE64_STRING: 0,
		DATA_URL: 1
	}	
};