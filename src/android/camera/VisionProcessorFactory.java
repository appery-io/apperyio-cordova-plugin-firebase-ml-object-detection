package io.appery.mlcordovaplugin.objectdetection.camera;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import org.json.JSONArray;

import io.appery.mlcordovaplugin.objectdetection.DetectionMode;

public class VisionProcessorFactory {
    private static final String TAG = VisionProcessorFactory.class.getSimpleName();
    private final Context context;
    private final DetectionMode detectionMode;
    private JSONArray args;
    private boolean showOverlay;

    @NonNull
    public static VisionProcessorFactory newInstance(Context context,
                                                     DetectionMode detectionMode,
                                                     JSONArray args) {
        return new VisionProcessorFactory(context, detectionMode, args);
    }

    public VisionProcessorFactory(Context context,
                                  DetectionMode detectionMode,
                                  JSONArray args) {
        this.context = context;
        this.detectionMode = detectionMode;
        this.args = args;
    }

    public VisionImageProcessor create() {
        VisionImageProcessor imageProcessor;
        switch (detectionMode) {
            case OBJECT_DETECTION:
                imageProcessor = new ObjectDetectorProcessor(context, args);
                break;
            default:
                throw new IllegalStateException("Invalid model name");
        }
        Log.i(TAG, String.format("Using %s Processor", detectionMode));
        return imageProcessor;
    }

    public void setShowOverlay(boolean showOverlay) {
        this.showOverlay = showOverlay;
    }
}
