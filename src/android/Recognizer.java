package io.appery.mlcordovaplugin.objectdetection;

import android.content.Context;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;

public interface Recognizer {
    void runRecognition(@NonNull Context context,
                        @NonNull final JSONArray args,
                        final OperationCallback callback)
            throws JSONException, IllegalArgumentException;

    void release();

    String getClassName();
}
