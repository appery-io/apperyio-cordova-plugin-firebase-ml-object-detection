package io.appery.mlcordovaplugin.objectdetection.camera;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ProgressBar;
import android.widget.ToggleButton;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.camera.core.CameraInfoUnavailableException;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.mlkit.common.MlKitException;

import org.apache.cordova.CordovaActivity;
import org.apache.cordova.CordovaInterface;
import org.json.JSONArray;
import org.json.JSONException;

import io.appery.mlcordovaplugin.objectdetection.DetectionMode;

/** Live preview demo app for ML Kit APIs using CameraX. */
public final class CameraXLivePreviewActivity extends CordovaActivity
        implements CompoundButton.OnCheckedChangeListener {
    private static final String TAG = "CameraXLivePreview";

    private static final String SELECTED_MODE_KEY = "selected_mode";
    private static final String SHOW_OVERLAY_KEY = "show_overlay";
    private PreviewView previewView;
    private GraphicOverlay graphicOverlay;
    private ProgressBar progressBar;

    @Nullable private ProcessCameraProvider cameraProvider;
    @Nullable private Preview previewUseCase;
    @Nullable private ImageAnalysis analysisUseCase;
    @Nullable private VisionImageProcessor imageProcessor;
    private boolean needUpdateGraphicOverlayImageSourceInfo;
    private CameraXViewModel cameraXViewModel;
    private DetectionMode selectedMode;
    private boolean showOverlay;
    private int lensFacing = CameraSelector.LENS_FACING_BACK;
    private CameraSelector cameraSelector;
    private FileUtil fileUtil;
    private static final int CAMERA_REQUEST_CODE = 100;

    public static void startForResult(@NonNull CordovaInterface cordova,
                                      DetectionMode detectionMode,
                                      boolean showOverlay,
                                      int requestCode) {
        Intent intent = new Intent(cordova.getActivity(), CameraXLivePreviewActivity.class);
        intent.putExtra(SELECTED_MODE_KEY, detectionMode);
        intent.putExtra(SHOW_OVERLAY_KEY, showOverlay);
        cordova.getActivity().startActivityForResult(intent, requestCode);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST_CODE);
        }

        if (savedInstanceState == null) {
            if (getIntent() != null) {
                selectedMode = (DetectionMode) getIntent().getSerializableExtra(SELECTED_MODE_KEY);
                showOverlay = getIntent().getBooleanExtra(SHOW_OVERLAY_KEY, true);
            } else {
                throw new IllegalArgumentException("Intent is null");
            }
        } else {
            selectedMode = (DetectionMode) savedInstanceState.getSerializable(SELECTED_MODE_KEY);
            showOverlay = savedInstanceState.getBoolean(SHOW_OVERLAY_KEY, true);
        }
        cameraSelector = new CameraSelector.Builder().requireLensFacing(lensFacing).build();

        setContentView(
                getResources().getIdentifier(
                        "objectdetection_live_preview",
                        "layout",
                        getPackageName()
                ));

        AppCompatButton closeBtn = (AppCompatButton) getViewById("close_btn");
        closeBtn.setOnClickListener(v -> {
            close();
        });

        previewView = (PreviewView) getViewById("preview_view");
        graphicOverlay = (GraphicOverlay) getViewById("graphic_overlay");
        progressBar = (ProgressBar) getViewById("progress_bar");

        ToggleButton facingSwitch = (ToggleButton) getViewById("facing_switch");
        facingSwitch.setOnCheckedChangeListener(this);

        cameraXViewModel = new ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory
                .getInstance(getApplication()))
                .get(CameraXViewModel.class);
        cameraXViewModel.getProcessCameraProvider()
                .observe(
                        this,
                        provider -> {
                            cameraProvider = provider;
                            bindAllCameraUseCases();
                        });

        fileUtil = new FileUtil(getApplicationContext());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE) {
            if (grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Intent intent = new Intent();
                Exception exception = new IllegalArgumentException("Camera permission wasn't granted");
                intent.putExtra(ERROR_KEY, exception);
                setResult(RESULT_CANCELED, intent);
                finish();
            }
        }
    }

    public static final String RESULT_KEY = "result_key";
    public static final String ERROR_KEY = "error_key";

    private void close() {
        if (imageProcessor != null) {
            previewView.setVisibility(View.VISIBLE);
            cordovaInterface.getThreadPool().execute(() -> {
                Intent intent = new Intent();
                try {
                    imageProcessor.stop();
                    JSONArray jsonResult = imageProcessor.resultToJSON();
                    String jsonFilename = FileUtil.buildCacheJSONFilename();
                    fileUtil.writeToFile(jsonResult.toString(), jsonFilename);
                    intent.putExtra(RESULT_KEY, jsonFilename);
                    postResult(RESULT_OK, intent);
                } catch (JSONException exception) {
                    intent.putExtra(ERROR_KEY, exception);
                    postResult(RESULT_CANCELED, intent);
                    exception.printStackTrace();
                }
            });
        }
    }

    @MainThread
    private void postResult(int resultCode, Intent intent) {
        runOnUiThread(() -> {
            previewView.setVisibility(View.INVISIBLE);
            setResult(resultCode, intent);
            finish();
        });
    }

    private View getViewById(String name) {
        return findViewById(findResId(name));
    }

    private int findResId(String name) {
        return getResources().getIdentifier(name,"id", getPackageName());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putSerializable(SELECTED_MODE_KEY, selectedMode);
        bundle.putBoolean(SHOW_OVERLAY_KEY, showOverlay);
    }

    @Override
    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
        if (cameraProvider == null) {
            return;
        }
        int newLensFacing =
                lensFacing == CameraSelector.LENS_FACING_FRONT
                        ? CameraSelector.LENS_FACING_BACK
                        : CameraSelector.LENS_FACING_FRONT;
        CameraSelector newCameraSelector =
                new CameraSelector.Builder().requireLensFacing(newLensFacing).build();
        try {
            if (cameraProvider.hasCamera(newCameraSelector)) {
                Log.d(TAG, "Set facing to " + newLensFacing);
                lensFacing = newLensFacing;
                cameraSelector = newCameraSelector;
                bindAllCameraUseCases();
            }
        } catch (CameraInfoUnavailableException e) {
            // Falls through
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        bindAllCameraUseCases();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (imageProcessor != null) {
            imageProcessor.stop();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (imageProcessor != null) {
            imageProcessor.stop();
        }
    }

    private void bindAllCameraUseCases() {
        if (cameraProvider != null) {
            // As required by CameraX API, unbinds all use cases before trying to re-bind any of them.
            cameraProvider.unbindAll();
            bindPreviewUseCase();
            bindAnalysisUseCase();
        }
    }

    private void bindPreviewUseCase() {
        if (cameraProvider == null) {
            return;
        }
        if (previewUseCase != null) {
            cameraProvider.unbind(previewUseCase);
        }

        Preview.Builder builder = new Preview.Builder();
        previewUseCase = builder.build();
        previewUseCase.setSurfaceProvider(previewView.getSurfaceProvider());
        cameraProvider.bindToLifecycle(/* lifecycleOwner= */ this, cameraSelector, previewUseCase);
    }

    private void bindAnalysisUseCase() {
        if (cameraProvider == null) {
            return;
        }
        if (analysisUseCase != null) {
            cameraProvider.unbind(analysisUseCase);
        }
        if (imageProcessor != null) {
            imageProcessor.stop();
        }

        try {
            VisionProcessorFactory factory = VisionProcessorFactory.newInstance(this, selectedMode, null);
            factory.setShowOverlay(showOverlay);
            imageProcessor = factory.create();
        } catch (Exception e) {
            Log.e(TAG, "Can not create image processor: " + selectedMode, e);
            return;
        }

        ImageAnalysis.Builder builder = new ImageAnalysis.Builder();
        analysisUseCase = builder.build();

        needUpdateGraphicOverlayImageSourceInfo = true;
        analysisUseCase.setAnalyzer(
                // imageProcessor.processImageProxy will use another thread to run the detection underneath,
                // thus we can just runs the analyzer itself on main thread.
                ContextCompat.getMainExecutor(this),
                imageProxy -> {
                    if (needUpdateGraphicOverlayImageSourceInfo) {
                        boolean isImageFlipped = lensFacing == CameraSelector.LENS_FACING_FRONT;
                        int rotationDegrees = imageProxy.getImageInfo().getRotationDegrees();
                        if (rotationDegrees == 0 || rotationDegrees == 180) {
                            graphicOverlay.setImageSourceInfo(
                                    imageProxy.getWidth(), imageProxy.getHeight(), isImageFlipped);
                        } else {
                            graphicOverlay.setImageSourceInfo(
                                    imageProxy.getHeight(), imageProxy.getWidth(), isImageFlipped);
                        }
                        needUpdateGraphicOverlayImageSourceInfo = false;
                    }
                    try {
                        imageProcessor.processImageProxy(imageProxy, graphicOverlay);
                    } catch (MlKitException e) {
                        Log.e(TAG, "Failed to process image. Error: " + e.getLocalizedMessage());
                    }
                });

        cameraProvider.bindToLifecycle(/* lifecycleOwner= */ this, cameraSelector, analysisUseCase);
    }
}
