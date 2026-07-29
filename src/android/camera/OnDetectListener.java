package io.appery.mlcordovaplugin.objectdetection.camera;

import androidx.annotation.Nullable;

import org.json.JSONObject;

public interface OnDetectListener {
    void onDetected(@Nullable JSONObject result, boolean capturedFrame);
}
