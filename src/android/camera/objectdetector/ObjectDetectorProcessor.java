/*
 * Copyright 2020 Google LLC. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.appery.mlcordovaplugin.objectdetection.camera;

import static com.google.mlkit.vision.objects.ObjectDetectorOptionsBase.SINGLE_IMAGE_MODE;

import android.content.Context;
import android.graphics.Rect;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.model.LocalModel;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.objects.DetectedObject;
import com.google.mlkit.vision.objects.ObjectDetection;
import com.google.mlkit.vision.objects.ObjectDetector;
import com.google.mlkit.vision.objects.ObjectDetectorOptionsBase;
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

import io.appery.mlcordovaplugin.objectdetection.CordovaArgumentUtils;
import io.appery.mlcordovaplugin.objectdetection.ObjectRecognizer;

/** A processor to run object detector. */
public class ObjectDetectorProcessor extends DetectorProcessorBase<DetectedObject> {
  private static final String TAG = "ObjectDetectorProcessor";
  private final ObjectDetector detector;
  private boolean detectMultipleObjects;
  private boolean classifyObjects;
  private String customModelPath;

  public ObjectDetectorProcessor(Context context, JSONArray args) {
    super(context, args);
    ObjectDetectorOptionsBase options;
    try {
      options = buildObjectDetectorOptions(args);
    } catch (JSONException e) {
      throw new IllegalArgumentException("Wrong input parameters");
    }
    detector = ObjectDetection.getClient(options);
  }

  @NonNull
  private ObjectDetectorOptionsBase buildObjectDetectorOptions(@NonNull JSONArray args)
          throws JSONException {
    int detectionMode = args.getInt(0) == SINGLE_IMAGE_MODE
            ? SINGLE_IMAGE_MODE
            : ObjectDetectorOptions.STREAM_MODE;

    this.detectMultipleObjects = args.optBoolean(1, false);
    this.classifyObjects = args.optBoolean(2, false);
    this.customModelPath = CordovaArgumentUtils.getString(args,3);
    super.showBoundingBox = args.optBoolean(4, true);

//    super.frameImageData = args.optBoolean(5, true);
//    super.frameImageResultType = args.optInt(6, 0);
//    super.setDelay(args.optInt(7, 500));
//    super.encodingType = args.optInt(8, 0);
//    super.setCompressFormat(encodingType);
//    int cameraDirectionIndex = Constants.ArgsIndex.CameraDirection.OBJECT_DETECTION;
//    super.cameraDirection = args.optInt(cameraDirectionIndex, 0);
    super.detectedImageData = args.optBoolean(10, true);

    LocalModel localModel = null;
    if(customModelPath != null){
      localModel = new LocalModel.Builder()
                      .setAssetFilePath(customModelPath)
                      .build();
    }

    ObjectDetectorOptions.Builder optionsBuilder = new ObjectDetectorOptions.Builder()
            .setDetectorMode(detectionMode);
    if (detectMultipleObjects) {
      optionsBuilder.enableMultipleObjects();
    }
    if (classifyObjects) {
      optionsBuilder.enableClassification();
    }
    ObjectDetectorOptions options = optionsBuilder.build();
    return ObjectRecognizer.customizeObjectDetectorOptions(options, localModel);
  }

  @Override
  public void stop() {
    super.stop();
    detector.close();
  }

  @Override
  protected Task<List<DetectedObject>> detectInImage(InputImage image) {
    return detector.process(image);
  }

  @Override
  protected void onSuccess(@NonNull List<DetectedObject> results,
                           @NonNull GraphicOverlay graphicOverlay) {
    super.onSuccess(results, graphicOverlay);
    if (showBoundingBox) {
      for (DetectedObject object : results) {
        graphicOverlay.add(new ObjectGraphic(graphicOverlay, object));
      }
    }
  }

  @Override
  protected int getBaseArgsStartIndex() {
    return 5;
  }

  @Override
  protected JSONObject resultsToJSON(List<DetectedObject> results,
                                     @Nullable String frameImage) throws JSONException {
    return ObjectRecognizer.detectedObjectsToJSON(results, frameImage, classifyObjects);
  }

  @Override
  protected JSONObject resultsToJSON(@Nullable String frameImage,
                                     List<Pair<DetectedObject, String>> resultsWithImages) throws JSONException {
    return ObjectRecognizer.detectedObjectsToJSON(frameImage, resultsWithImages, classifyObjects);
  }

  @Override
  protected Rect extractBoundingBox(@NonNull DetectedObject detectedObject) {
    return detectedObject.getBoundingBox();
  }

  @Override
  protected void onFailure(@NonNull Exception e) {
    Log.e(TAG, "Object detection failed!", e);
  }
}
