package io.appery.mlcordovaplugin.objectdetection;

import static io.appery.mlcordovaplugin.objectdetection.ApperyioMLCordovaPlugin.ActionConstants.ACTION_OBJECT_RECOGNITION;
import static io.appery.mlcordovaplugin.objectdetection.ApperyioMLCordovaPlugin.ActionConstants.ACTION_START_REALTIME_OBJECT_DETECTION;
import static io.appery.mlcordovaplugin.objectdetection.ApperyioMLCordovaPlugin.ActionConstants.ACTION_STOP_REALTIME_DETECTION;
import static io.appery.mlcordovaplugin.objectdetection.ApperyioMLCordovaPlugin.ActionConstants.ACTION_STOP_REALTIME_OBJECT_DETECTION;
import static io.appery.mlcordovaplugin.objectdetection.camera.CameraXLivePreviewActivity.ERROR_KEY;
import static io.appery.mlcordovaplugin.objectdetection.camera.CameraXLivePreviewActivity.RESULT_KEY;

import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentResultListener;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaInterface;
import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.CordovaWebView;
import org.apache.cordova.PluginResult;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import io.appery.mlcordovaplugin.objectdetection.camera.CameraXLivePreviewActivity;
import io.appery.mlcordovaplugin.objectdetection.camera.CameraXLivePreviewFragment;
import io.appery.mlcordovaplugin.objectdetection.camera.Constants;
import io.appery.mlcordovaplugin.objectdetection.camera.FileUtil;

/**
 * This class echoes a string called from JavaScript.
 */
public class ApperyioMLCordovaPlugin extends CordovaPlugin {

    public final static class ActionConstants {
        static final String ACTION_OBJECT_RECOGNITION = "recognizeObject";

        static final String ACTION_START_REALTIME_OBJECT_DETECTION = "startRealTimeObjectDetection";
        static final String ACTION_STOP_REALTIME_OBJECT_DETECTION = "stopRealTimeObjectDetection";

        static final String ACTION_STOP_REALTIME_DETECTION = "stopRealTimeDetection";
    }

    private static final String TAG = ApperyioMLCordovaPlugin.class.getSimpleName();

    private static final String ACTION_CUSTOM_MODELS_RUN = "CustomModels.run";

    private final Recognizers recognizers = new Recognizers();
    private FileUtil fileUtil = null;
    private OperationCallback operationCallback;

    @Override
    public void initialize(CordovaInterface cordova, CordovaWebView webView) {
        super.initialize(cordova, webView);
    }

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        operationCallback = createOperationCallback(callbackContext, action);

        switch (action) {
            case ACTION_STOP_REALTIME_OBJECT_DETECTION:
            case ACTION_STOP_REALTIME_DETECTION:
                stopLiveVideoSession();
                return true;
            case ACTION_OBJECT_RECOGNITION:
                return runRecognition(ObjectRecognizer.class.getName(), args, callbackContext);
            case ACTION_START_REALTIME_OBJECT_DETECTION:
                runLiveVideoSession(DetectionMode.OBJECT_DETECTION, args);
                return true;
        }
        return false;
    }

    static final class CameraRequestCodes {
        final static int POSES_REQUEST_CODE = 10;
        final static int BARCODES_REQUEST_CODE = 11;
        final static int FACES_REQUEST_CODE = 12;

        static boolean contains(int requestCode) {
            return requestCode == POSES_REQUEST_CODE
                    || requestCode == BARCODES_REQUEST_CODE
                    || requestCode == FACES_REQUEST_CODE;
        }
    }

    private void performWithCamera(@NonNull DetectionMode detectionMode,
                                   int requestCode,
                                   boolean showOverlay) {
        cordova.setActivityResultCallback(this);
        CameraXLivePreviewActivity.startForResult(cordova, detectionMode, showOverlay, requestCode);
    }

    private void performWithCamera(@NonNull DetectionMode detectionMode,
                                   int requestCode) {
        performWithCamera(detectionMode, requestCode, true);
    }

    private void runLiveVideoSession(DetectionMode detectionMode, JSONArray args) {
        runOnUiThread(() -> {
            setFragmentResultListener(detectionMode);

            FragmentManager fragmentManager = cordova.getActivity().getSupportFragmentManager();
            if (fragmentManager.findFragmentById(android.R.id.content) == null) {
                CameraXLivePreviewFragment fragment = CameraXLivePreviewFragment
                        .newInstance(detectionMode, args);
                fragmentManager.beginTransaction()
                        .add(android.R.id.content, fragment)
                        .addToBackStack(CameraXLivePreviewFragment.TAG)
                        .commit();
            }
        });
    }

    private void stopLiveVideoSession() {
        operationCallback.onSuccess(false);
        runOnUiThread(() -> {
        FragmentManager fragmentManager = cordova.getActivity().getSupportFragmentManager();
        Fragment fragment = fragmentManager.findFragmentById(android.R.id.content);
        if (fragment instanceof CameraXLivePreviewFragment && fragment.isResumed()) {
            ((CameraXLivePreviewFragment)fragment).close();
        }
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent intent) {
        if (CameraRequestCodes.contains(requestCode)) {
            if (operationCallback != null && intent != null) {
                String fileName = intent.getStringExtra(RESULT_KEY);
                if (fileName != null) {
                        cordova.getThreadPool().execute(() -> {
                            JSONArray resultJson;
                            try {
                                String resultString = getFileUtil().readFromFile(fileName);
                                resultJson = new JSONArray(resultString);
                                JSONArray finalResultJson = resultJson;

                                getFileUtil().deleteFile(fileName);
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    operationCallback.onSuccess(finalResultJson);
                                });

                                runOnUiThread(()
                                        -> operationCallback.onSuccess(finalResultJson));
                            } catch (JSONException exception) {
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    operationCallback.onFailure(exception);
                                });
                                exception.printStackTrace();
                            }
                        });
                } else {
                    Exception exception = (Exception) intent.getSerializableExtra(ERROR_KEY);
                    operationCallback.onFailure(exception);
                }
            }
        }
    }

    private boolean runRecognition(String recognizerClassName,
                                   JSONArray args,
                                   CallbackContext callbackContext) {
        cordova.getThreadPool().execute(() -> {
            try {
                recognizers.getRecognizer(recognizerClassName)
                        .runRecognition(cordova.getContext(), args, operationCallback);
            } catch (Exception initializationException) {
                initializationException.printStackTrace();
                callbackContext.error("Invalid parameters");
            }
        });
        return true;
    }

    @Override
    public void onDestroy() {
        fragmentResultListener = null;
        recognizers.releaseAll();
        operationCallback = null;
        super.onDestroy();
    }

    private synchronized FileUtil getFileUtil() {
        if (fileUtil == null) {
            fileUtil = new FileUtil(cordova.getContext().getApplicationContext());
        }
        return fileUtil;
    }

    private OperationCallback createOperationCallback(CallbackContext callbackContext, String
            action) {
        return new OperationCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Operation successful  with no result for action: " + action);
                callbackContext.success();
            }

            @Override
            public void onSuccess(JSONObject resultValue) {
                Log.d(TAG, "Operation successful for action: " + action);
                callbackContext.success(resultValue);
            }

            @Override
            public void onSuccess(JSONObject resultValue, boolean toKeepCallback) {
                Log.d(TAG, "Operation successful for action: " + action);
                PluginResult pluginResult = new PluginResult(PluginResult.Status.OK, resultValue);
                pluginResult.setKeepCallback(toKeepCallback);
                callbackContext.sendPluginResult(pluginResult);
            }

            @Override
            public void onSuccess(boolean toKeepCallback) {
                Log.d(TAG, "Operation successful for action: " + action);
                PluginResult pluginResult = new PluginResult(PluginResult.Status.OK);
                pluginResult.setKeepCallback(toKeepCallback);
                callbackContext.sendPluginResult(pluginResult);
            }

            @Override
            public void onSuccess(JSONArray resultValue) {
                Log.d(TAG, "Operation successful for action: " + action);
                callbackContext.success(resultValue);
            }

            @Override
            public void onSuccess(String resultValue) {
                Log.d(TAG, "Operation successful for action: " + action);
                callbackContext.success(resultValue);
            }

            @Override
            public void onFailure(Throwable error) {
                Log.d(TAG, "Operation failed for action: " + action + ". Error: " + error.getMessage());
                callbackContext.error(error.getMessage());
            }
        };
    }

    private FragmentResultListener fragmentResultListener = null;

    @MainThread
    public void setFragmentResultListener(DetectionMode detectionMode) {
        if (fragmentResultListener == null) {
            fragmentResultListener = (requestKey, bundle) -> {
                if (DetectionMode.contains(requestKey)) {
                    String jsonExtra = bundle.getString(Constants.RESULT_KEY);
                    boolean capturedFrame = bundle.getBoolean(Constants.CAPTURED_FRAME_KEY, false);
                    handleDetectedResult(jsonExtra, capturedFrame);
                } else if (Constants.TERMINATION_KEY.equals(requestKey)) {
                    if (operationCallback != null) {
                        operationCallback.onSuccess(false);
                    }
                }
            };
            FragmentManager fragmentManager = cordova.getActivity().getSupportFragmentManager();
            fragmentManager.setFragmentResultListener(
                    detectionMode.toString(),
                    cordova.getActivity(),
                    fragmentResultListener
            );
            fragmentManager.setFragmentResultListener(
                    Constants.TERMINATION_KEY,
                    cordova.getActivity(),
                    fragmentResultListener
            );
        }
    }

    private void handleDetectedResult(@Nullable String jsonExtra, boolean capturedFrame) {
        if (operationCallback != null) {
            if (jsonExtra != null) {
                try {
                    JSONObject output = new JSONObject(jsonExtra);
                    runOnUiThread(() -> {
                        operationCallback.onSuccess(output, true);
                    });
                } catch (JSONException exception) {
                    exception.printStackTrace();
                    operationCallback.onFailure(exception);
                }
            } else {
                if (capturedFrame) {
                    cordova.getThreadPool().execute(() -> {
                        try {
                            String filename = FileUtil.buildCacheJSONFilename();
                            String cacheJson = getFileUtil().readFromFile(filename);
                            JSONObject output = new JSONObject(cacheJson);
                            runOnUiThread(() -> {
                                operationCallback.onSuccess(output, true);
                            });
                        } catch (JSONException exception) {
                            exception.printStackTrace();
                            operationCallback.onFailure(exception);
                        }
                    });
                }
            }
        }
    }

    private void runOnUiThread(Runnable runnable) {
        cordova.getActivity().runOnUiThread(runnable);
    }
}
