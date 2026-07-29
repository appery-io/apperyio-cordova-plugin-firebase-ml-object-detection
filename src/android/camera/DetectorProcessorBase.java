package io.appery.mlcordovaplugin.objectdetection.camera;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public abstract class DetectorProcessorBase<T> extends VisionProcessorBase<T> {
    protected boolean showBoundingBox;
    protected boolean frameImageData;
    protected int frameImageResultType;
    private int delay;
    protected int encodingType;
    protected Bitmap.CompressFormat compressFormat;
    protected int cameraDirection;
    protected boolean detectedImageData;
    private FileUtil fileUtil = null;

    protected DetectorProcessorBase(Context context, JSONArray args) {
        super(context);
        this.parseArgs(args);
        super.initFrameCaptureExecutor();
    }

    protected DetectorProcessorBase(Context context) {
        super(context);
        super.initFrameCaptureExecutor();
    }

    @Override
    protected void onSuccess(@NonNull List<T> results, @NonNull GraphicOverlay graphicOverlay) {
        if (onDetectListener != null) {
            if (!results.isEmpty() && (System.currentTimeMillis() - currentTs > delay)) {
                super.currentTs = System.currentTimeMillis();
                if (frameImageData || detectedImageData) {
                    if (originalCameraImage != null) {
                        captureFrame(results, originalCameraImage);
                    }
                } else {
                    super.runOnBackgroundThread(() -> {
                        try {
                            JSONObject result = resultsToJSON(results, null);
                            onDetectListener.onDetected(result, false);
                        } catch (JSONException e) {
                            e.printStackTrace();
                        }
                    });
                }
            }
        }
    }

    protected void captureFrame(@NonNull List<T> results,
                                @NonNull Bitmap imageBitmap) {
        super.runOnBackgroundThread(() -> {
            String base64Frame = null;
            if (frameImageData) {
                base64Frame = captureFrame(imageBitmap, compressFormat);
            }
            try {
                JSONObject output;
                if (frameImageData && !detectedImageData) {
                    output = resultsToJSON(results, base64Frame);
                } else {
                    List<Pair<T, String>> resultsWithImages = new ArrayList<>();
                    for (T item: results) {
                        String resultImage = captureFrame(
                                imageBitmap,
                                compressFormat,
                                extractBoundingBox(item)
                        );
                        resultsWithImages.add(new Pair<>(item, resultImage));
                    }
                    output = resultsToJSON(base64Frame, resultsWithImages);
                }
                // write json output to file
                String filename = FileUtil.buildCacheJSONFilename();
                getFileUtil().writeToFile(output.toString(), filename);
                onDetectListener.onDetected(output, true);
            } catch (JSONException exception) {
                exception.printStackTrace();
            }
        });
    }

    protected void parseArgs(@NonNull JSONArray args) {
        int startIndex = getBaseArgsStartIndex();

        this.frameImageData = args.optBoolean(startIndex, true);
        this.frameImageResultType = args.optInt(++startIndex, 0);
        this.setDelay(args.optInt(++startIndex, 500));
        this.encodingType = args.optInt(++startIndex, 0);
        this.setCompressFormat(encodingType);
        this.cameraDirection = args.optInt(++startIndex, 0);
//        this.detectedImageData = args.optBoolean(++startIndex, true);
    }

    protected abstract int getBaseArgsStartIndex();

    protected abstract JSONObject resultsToJSON(List<T> results, @Nullable String frameImage) throws JSONException;

    protected JSONObject resultsToJSON(@Nullable String frameImage,
                                                 List<Pair<T, String>> resultsWithImages)
            throws JSONException {
        throw new UnsupportedOperationException("resultsToJSON(String, List<Pair<T, String>>) " +
                "is not supported by this feature");
    }

    protected Rect extractBoundingBox(T item) {
        throw new UnsupportedOperationException("extractBoundingBox(T item) is not supported by this feature");
    }

    public String captureFrame(@NonNull Bitmap imageBitmap,
                               @NonNull Bitmap.CompressFormat compressFormat) {
        String frameBase64 = FileUtil.bitmapToBase64(imageBitmap, compressFormat);
        return getFileUtil().buildFrameImage(
                frameBase64,
                frameImageResultType,
                getCompressFormat()
        );
    }

    public String captureFrame(@NonNull Bitmap imageBitmap,
                               @NonNull Bitmap.CompressFormat compressFormat,
                               Rect boundingBox) {
        Bitmap croppedBitmap = cropBitmap(imageBitmap, boundingBox);
        String frameBase64 = FileUtil.bitmapToBase64(croppedBitmap, compressFormat);
        return getFileUtil().buildFrameImage(
                frameBase64,
                frameImageResultType,
                getCompressFormat()
        );
    }

    protected void setCompressFormat(int encodingType) {
        switch (encodingType) {
            case 1:
                this.compressFormat = Bitmap.CompressFormat.PNG;
                break;
            case 0:
            default:
                this.compressFormat = Bitmap.CompressFormat.JPEG;
                break;
        }
    }

    public static Bitmap cropBitmap(@NonNull Bitmap bitmap, @NonNull Rect rect) {
        int w = rect.right - rect.left;
        int h = rect.bottom - rect.top;
        Bitmap cropBitmap = Bitmap.createBitmap(w, h, bitmap.getConfig());
        Canvas canvas = new Canvas(cropBitmap);
        canvas.drawBitmap(bitmap, -rect.left, -rect.top, null);
        return cropBitmap;
    }

    /**
     *
     * @param delay should be > 500 millis
     */
    protected void setDelay(int delay) {
        this.delay = Math.max(delay, 500);
    }

    public String getCompressFormat() {
        return compressFormat.toString().toLowerCase();
    }

    protected FileUtil getFileUtil() {
        if (fileUtil == null) {
            fileUtil = new FileUtil(context);
        }
        return fileUtil;
    }
}
