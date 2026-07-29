package io.appery.mlcordovaplugin.objectdetection;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Created by Yauheniya Hrynkevich on 25/02/2020
 */
public interface OperationCallback {

    void onSuccess();

    void onSuccess(JSONObject resultValue);

    void onSuccess(JSONArray resultValue);

    void onSuccess(boolean toKeepCallback);

    void onSuccess(JSONObject resultValue, boolean toKeepCallback);

    void onSuccess(String resultValue);

    void onFailure(Throwable error);
}
