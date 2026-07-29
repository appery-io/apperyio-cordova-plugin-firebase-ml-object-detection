package io.appery.mlcordovaplugin.objectdetection.camera;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.mlkit.common.MlKitException;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import io.appery.mlcordovaplugin.objectdetection.DetectionMode;

public class CameraXLivePreviewFragment extends Fragment {
    public static final String TAG = CameraXLivePreviewFragment.class.getSimpleName();
    private AppCompatButton closeBtn;
    private static final String SELECTED_MODE_KEY = "selected_mode_key";
    private static final String ARGS_KEY = "args_key";
    private PreviewView previewView;
    private GraphicOverlay graphicOverlay;
    private ProgressBar progressBar;

    @Nullable private ProcessCameraProvider cameraProvider;
    @Nullable private Preview previewUseCase;
    @Nullable private ImageAnalysis analysisUseCase;
    private VisionImageProcessor imageProcessor;
    private boolean needUpdateGraphicOverlayImageSourceInfo;

    private CameraXViewModel cameraXViewModel;
    private DetectionMode selectedMode;
    private int lensFacing = CameraSelector.LENS_FACING_BACK;
    private CameraSelector cameraSelector;
    private static final int CAMERA_REQUEST_CODE = 100;
    private boolean isStopped = false;

    @NonNull
    public static CameraXLivePreviewFragment newInstance(DetectionMode selectedMode,
                                                         @NonNull JSONArray args) {
        CameraXLivePreviewFragment fragment = new CameraXLivePreviewFragment();
        Bundle bundle = new Bundle();
        bundle.putString(CameraXLivePreviewFragment.ARGS_KEY, args.toString());
        bundle.putSerializable(CameraXLivePreviewFragment.SELECTED_MODE_KEY, selectedMode);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate");
        OnBackPressedCallback callback = new OnBackPressedCallback(true /* enabled by default */) {
            @Override
            public void handleOnBackPressed() {
                // Handle the back button event
                close();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        selectedMode = (DetectionMode) args.getSerializable(SELECTED_MODE_KEY);
        String paramsStr = args.getString(ARGS_KEY);
        JSONArray params;
        try {
            params = new JSONArray(paramsStr);
            int cameraDirectionIndex;
            switch (selectedMode) {
                case FACE_DETECTION:
                    cameraDirectionIndex = Constants.ArgsIndex.CameraDirection.FACE_DETECTION;
                    break;
                case OBJECT_DETECTION:
                    cameraDirectionIndex = Constants.ArgsIndex.CameraDirection.OBJECT_DETECTION;
                    break;
                case POSE_DETECTION:
                    cameraDirectionIndex = Constants.ArgsIndex.CameraDirection.POSE_DETECTION;
                    break;
                case LABEL_RECOGNITION:
                    cameraDirectionIndex = Constants.ArgsIndex.CameraDirection.IMAGE_LABELING;
                    break;
                default:
                    cameraDirectionIndex = 0;
                    break;
            }
            int cameraDirection = params.optInt(cameraDirectionIndex, 0);
            lensFacing = convertLensFacing(cameraDirection);
        } catch (JSONException e) {
            throw new IllegalArgumentException("failure to create input params jsonArray");
        }
        cameraXViewModel = new ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory
                .getInstance(requireActivity().getApplication()))
                .get(CameraXViewModel.class);
        cameraXViewModel.setCordovaArgs(params);
        cameraXViewModel.getProcessCameraProvider().observe(
                getViewLifecycleOwner(),
                provider -> {
                    cameraProvider = provider;
                    bindAllCameraUseCases();
                });
        int layoutIdentifier = getResources().getIdentifier(
                "objectdetection_live_preview",
                "layout",
                requireActivity().getPackageName()
        );
        return inflater.inflate(layoutIdentifier, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        previewView = (PreviewView) getViewById(view, "preview_view");
        graphicOverlay = (GraphicOverlay) getViewById(view, "graphic_overlay");
        progressBar = (ProgressBar) getViewById(view, "progress_bar");
        closeBtn = (AppCompatButton) getViewById(view, "close_btn");
        closeBtn.setOnClickListener(v -> {
            notifyClose();
            close();
        });

        if (requireActivity().checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST_CODE);
        }

        cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            requireActivity().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public void close() {
        this.isStopped = true;
        if (imageProcessor != null) {
            imageProcessor.stop();
        }
        requireActivity().getSupportFragmentManager().popBackStackImmediate();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE) {
            if (grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                close();
            }
        }
    }

    private View getViewById(@NonNull View view, String name) {
        return view.findViewById(findResId(name));
    }

    private int findResId(String name) {
        return getResources().getIdentifier(name,"id", requireActivity().getPackageName());
    }

    @Override
    public void onResume() {
        super.onResume();
        bindAllCameraUseCases();
    }

    @Override
    public void onPause() {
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
            imageProcessor = VisionProcessorFactory.newInstance(
                    requireActivity(),
                    selectedMode,
                    cameraXViewModel.getCordovaArgs()
            ).create();
            setOnDetectListener(selectedMode);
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
                ContextCompat.getMainExecutor(requireActivity()),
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

    private void setOnDetectListener(@NonNull DetectionMode detectionMode) {
        imageProcessor.setOnDetectListener((result, capturedFrame)
                -> runOnUiThread(()
                -> sendResultToParentActivity(detectionMode, result, capturedFrame)));
    }

    @MainThread
    private void runOnUiThread(Runnable runnable) {
        if(!isStopped) {
        requireActivity().runOnUiThread(runnable);
        }
    }

    @MainThread
    private void sendResultToParentActivity(@NonNull DetectionMode detectionMode,
                                            @Nullable JSONObject result,
                                            boolean capturedFrame) {
        if (capturedFrame) {
            sendResultToParentActivity(
                    detectionMode.toString(),
                    null,
                    true
            );
        } else if (result != null) {
            sendResultToParentActivity(
                    detectionMode.toString(),
                    result.toString(),
                    false
            );
        }
    }

    @MainThread
    private void sendResultToParentActivity(String requestKey,
                                            String result,
                                            boolean capturedFrame) {
        Bundle bundle = new Bundle();
        bundle.putString(Constants.RESULT_KEY, result);
        bundle.putBoolean(Constants.CAPTURED_FRAME_KEY, capturedFrame);
        getParentFragmentManager().setFragmentResult(requestKey, bundle);
    }

    @MainThread
    private void notifyClose() {
        getParentFragmentManager().setFragmentResult(Constants.TERMINATION_KEY, new Bundle());
    }

    private static int convertLensFacing(int cameraDirection) {
        switch (cameraDirection) {
            case 1:
                return CameraSelector.LENS_FACING_FRONT;
            case 0:
            default:
                return CameraSelector.LENS_FACING_BACK;
        }
    }
}
