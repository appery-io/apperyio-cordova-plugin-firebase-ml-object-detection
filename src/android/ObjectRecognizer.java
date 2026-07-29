package io.appery.mlcordovaplugin.objectdetection;

import android.content.Context;
import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;

import com.google.mlkit.common.model.LocalModel;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.objects.DetectedObject;
import com.google.mlkit.vision.objects.ObjectDetection;
import com.google.mlkit.vision.objects.ObjectDetector;
import com.google.mlkit.vision.objects.ObjectDetectorOptionsBase;
import com.google.mlkit.vision.objects.custom.CustomObjectDetectorOptions;
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;

import io.appery.mlcordovaplugin.objectdetection.camera.DetectorProcessorBase;
import io.appery.mlcordovaplugin.objectdetection.camera.FileUtil;

/**
 * Created by Yauheniya Hrynkevich on 04/03/2020
 */
public class ObjectRecognizer implements Recognizer {
    private ObjectDetector objectDetector;
    private FileUtil fileUtil;
    private static final int SINGLE_IMAGE_MODE = 2;

    @Override
    public void runRecognition(@NonNull Context context,
                        @NonNull JSONArray args,
                        OperationCallback callback)
            throws JSONException, IllegalArgumentException {
        fileUtil = new FileUtil(context);
        try {
            String imageFilePath = CordovaArgumentUtils.getString(args,0);
            if (imageFilePath == null) {
                throw new IllegalArgumentException("Image path is null");
            }

            int detectionMode = args.getInt(1) == SINGLE_IMAGE_MODE
                    ? ObjectDetectorOptions.SINGLE_IMAGE_MODE
                    : ObjectDetectorOptions.STREAM_MODE;

            boolean detectMultipleObjects = args.optBoolean(2, false);
            boolean classifyObjects = args.optBoolean(3, false);
            String customModelPath = CordovaArgumentUtils.getString(args,4);
            boolean userBase64 = args.optBoolean(5, false);

            boolean detectedObjectImageData = args.optBoolean(6, true);
            int encodingType = args.optInt(7, 0);
            int detectedObjectImageResultType = args.optInt(8, 0);

            objectDetector = buildObjectDetector(
                    detectionMode,
                    detectMultipleObjects,
                    classifyObjects,
                    customModelPath
            );
            InputImage image = InputImageUtils.getImage(context, imageFilePath, userBase64);
            objectDetector
                    .process(image)
                    .addOnSuccessListener(detectedObjects -> {
                try {
                    JSONObject rootJson = new JSONObject();
                    JSONArray entities = new JSONArray();
                    rootJson.put("objects", entities);
                    for (DetectedObject object : detectedObjects) {
                        try {
                            JSONObject detectedObject = detectedObjectToJSON(object, classifyObjects);
                            if (detectedObjectImageData) {
                                Bitmap bitmap = image.getBitmapInternal();
                                if (bitmap != null) {
                                    String objectImage = getObjImage(
                                            bitmap,
                                            object,
                                            encodingType,
                                            detectedObjectImageResultType
                                    );
                                    detectedObject.put("objectImage", objectImage);
                                }
                            }
                            entities.put(detectedObject);
                        } catch (JSONException jsonException) {
                            jsonException.printStackTrace();
                            callback.onFailure(jsonException);
                        }
                    }
                    callback.onSuccess(rootJson);
                } catch (JSONException jsonException) {
                    jsonException.printStackTrace();
                    callback.onFailure(jsonException);
                }
            }).addOnFailureListener(exception -> {
                exception.printStackTrace();
                callback.onFailure(exception);
            });
        } catch (IOException ioException) {
            ioException.printStackTrace();
            callback.onFailure(ioException);
        }
    }

    @NonNull
    public static ObjectDetector buildObjectDetector(int detectionMode,
                                                     boolean detectMultipleObjects,
                                                     boolean classifyObjects,
                                                     @Nullable String customModelPath) {
        ObjectDetectorOptions.Builder optionsBuilder = new ObjectDetectorOptions.Builder()
                .setDetectorMode(detectionMode);
        if (detectMultipleObjects) {
            optionsBuilder.enableMultipleObjects();
        }
        if (classifyObjects) {
            optionsBuilder.enableClassification();
        }
        ObjectDetectorOptions options = optionsBuilder.build();
        LocalModel localModel = null;
        if(customModelPath != null){
            localModel =
                    new LocalModel.Builder()
                            .setAssetFilePath(customModelPath)
                            .build();
        }
        return ObjectDetection.getClient(
                customizeObjectDetectorOptions(options, localModel)
        );
    }

    private String getObjImage(@NonNull Bitmap bitmap,
                                @NonNull DetectedObject detectedObject,
                                int encodingType,
                                int detectedFaceImageResultType) {
        Bitmap cropped = DetectorProcessorBase.cropBitmap(bitmap, detectedObject.getBoundingBox());
        return fileUtil.getCroppedImage(cropped, encodingType, detectedFaceImageResultType);
    }

    @NonNull
    public static JSONObject detectedObjectsToJSON(@NonNull List<DetectedObject> detectedObjects,
                                                   @Nullable String frameImage,
                                                   boolean classifyObjects) throws JSONException {
        JSONObject rootJson = new JSONObject();
        JSONArray entities = new JSONArray();
        if (frameImage != null) {
            rootJson.put("frameImage", frameImage);
        }
        rootJson.put("objects", entities);
        for (DetectedObject object : detectedObjects) {
            JSONObject detectedObject = detectedObjectToJSON(object, classifyObjects);
            entities.put(detectedObject);
        }
        return rootJson;
    }

    @NonNull
    public static JSONObject detectedObjectsToJSON(@Nullable String frameImage,
                                                   @NonNull List<Pair<DetectedObject, String>> objectsWithImages,
                                                   boolean classifyObjects) throws JSONException {
        JSONObject rootJson = new JSONObject();
        JSONArray entities = new JSONArray();
        if (frameImage != null) {
            rootJson.put("frameImage", frameImage);
        }
        rootJson.put("objects", entities);
        for (int i = 0, facesSize = objectsWithImages.size(); i < facesSize; i++) {
            DetectedObject object = objectsWithImages.get(i).first;
            JSONObject detectedObject = detectedObjectToJSON(object, classifyObjects);
            String objImage = objectsWithImages.get(i).second;
            if (objImage != null) {
                detectedObject.put("objectImage", objImage);
            }
            entities.put(detectedObject);
        }
        return rootJson;
    }

    @NonNull
    public static JSONObject detectedObjectToJSON(@NonNull DetectedObject object,
                                                  boolean classifyObjects) throws JSONException {
        JSONObject detectedObject = new JSONObject();
        detectedObject.put("trackingId", object.getTrackingId());
        detectedObject.put("boundingBox", new BoundingBox(object.getBoundingBox()).toJsonObject());
        if (classifyObjects) {
            JSONArray labels = new JSONArray();
            for (DetectedObject.Label label : object.getLabels()) {
                JSONObject detectedLabel = new JSONObject();
                detectedLabel.put("category", label.getIndex());
                detectedLabel.put("confidence", label.getConfidence());
                labels.put(detectedLabel);
            }
            detectedObject.put("labels", labels);
        }
        return detectedObject;
    }

    @Override
    public void release() {
        if (objectDetector != null) {
            objectDetector.close();
        }
    }

    @Override
    public String getClassName() {
        return ObjectRecognizer.class.getName();
    }

    public static ObjectDetectorOptionsBase customizeObjectDetectorOptions(ObjectDetectorOptions options,
                                                                           LocalModel localModel){
        ObjectDetectorOptionsBase objectDetectorOptions = options;
        if(localModel != null){
            CustomObjectDetectorOptions.Builder customObjectDetectorOptionsBuilder
                    = new CustomObjectDetectorOptions.Builder(localModel);
            customObjectDetectorOptionsBuilder.setDetectorMode(options.getDetectorMode());
            if(options.isMultipleObjectsEnabled()){
                customObjectDetectorOptionsBuilder.enableMultipleObjects();
            }
            if(options.isClassificationEnabled()){
                customObjectDetectorOptionsBuilder.enableClassification();
            }
            objectDetectorOptions = customObjectDetectorOptionsBuilder.build();
        }
        return objectDetectorOptions;
    }
}
