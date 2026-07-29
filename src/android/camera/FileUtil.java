package io.appery.mlcordovaplugin.objectdetection.camera;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.Locale;

public class FileUtil {
    private static final String TAG = FileUtil.class.getName();
    private final Context appContext;

    public FileUtil(Context appContext) {
        this.appContext = appContext;
    }

    @WorkerThread
    public void writeToFile(String data, String fileName) {
        try {
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(
                    appContext.openFileOutput(fileName, Context.MODE_PRIVATE)
            );
            outputStreamWriter.write(data);
            outputStreamWriter.close();
        }
        catch (IOException e) {
            Log.e("Exception", "File write failed: " + e);
        }
    }

    @WorkerThread
    public String readFromFile(String fileName) {
        String ret = "";

        try {
            InputStream inputStream = appContext.openFileInput(fileName);
            if (inputStream != null ) {
                InputStreamReader inputStreamReader = new InputStreamReader(inputStream);
                BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
                String receiveString = "";
                StringBuilder stringBuilder = new StringBuilder();

                while ( (receiveString = bufferedReader.readLine()) != null ) {
                    stringBuilder.append("\n").append(receiveString);
                }

                inputStream.close();
                ret = stringBuilder.toString();
            }
        }
        catch (FileNotFoundException e) {
            Log.e(TAG, "File not found: " + e);
        } catch (IOException e) {
            Log.e(TAG, "Can not read file: " + e);
        }
        return ret;
    }

    @WorkerThread
    public boolean deleteFile(String fileName) {
        return appContext.deleteFile(fileName);
    }

    @NonNull
    public static String buildFrameFilename() {
        return "frame" + ".bmp";
    }

    @NonNull
    public static String buildCropFrameFilename(int i) {
        return "face_image_" + i + ".bmp";
    }

    @NonNull
    public static String buildCacheJSONFilename() {
        return "captured_cache.json";
    }

    public static String bitmapToBase64(@NonNull Bitmap bitmap,
                                        int encodingType) {
        Bitmap.CompressFormat compressFormat;
        switch (encodingType) {
            case 1:
                compressFormat = Bitmap.CompressFormat.PNG;
                break;
            case 0:
            default:
                compressFormat = Bitmap.CompressFormat.JPEG;
                break;
        }
        return bitmapToBase64(bitmap, compressFormat);
    }

    public static String bitmapToBase64(@NonNull Bitmap bitmap,
                                        @NonNull Bitmap.CompressFormat compressFormat) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        bitmap.compress(compressFormat, 100, outputStream);
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP);
    }

    @NonNull
    public static String writeBase64ToFile(@NonNull Context context,
                                           @NonNull String base64,
                                           @NonNull String fileName) throws IOException {
        File file;
        file = new File(context.getCacheDir(), fileName);
        file.createNewFile();
        byte[] bytes = Base64.decode(base64, Base64.NO_WRAP);
        FileOutputStream fos = new FileOutputStream(file);
        fos.write(bytes);
        fos.close();
        return file.getPath();
    }

    public String readFrameImageFromFile(@NonNull String fileName,
                                         int frameImageResultType,
                                         @Nullable String compressFormat) throws IOException {
        String frameImage;
        String frameBase64 = readBase64FromFile(fileName);
        if (compressFormat == null) {
            compressFormat = Bitmap.CompressFormat.JPEG.toString().toLowerCase();
        }
        switch (frameImageResultType) {
            case Constants.FrameResultType.DATA_URL:
                frameImage = buildDataURL(frameBase64, compressFormat);
                break;
            case Constants.FrameResultType.BASE64_STRING:
            default:
                frameImage = frameBase64;
                break;
        }
        return frameImage;
    }

    public String getCroppedImage(@NonNull Bitmap cropped,
                                   int encodingType,
                                   int detectedFaceImageResultType) {
        Bitmap.CompressFormat compressFormat;
        switch (encodingType) {
            case 1:
                compressFormat = Bitmap.CompressFormat.PNG;
                break;
            case 0:
            default:
                compressFormat = Bitmap.CompressFormat.JPEG;
                break;
        }
        String base64 = FileUtil.bitmapToBase64(cropped, encodingType);
        return buildFrameImage(
                base64,
                detectedFaceImageResultType,
                compressFormat.toString().toLowerCase()
        );
    }

    public String buildFrameImage(@NonNull String frameBase64,
                                  int frameImageResultType,
                                  @Nullable String compressFormat) {
        String frameImage;
        if (compressFormat == null) {
            compressFormat = Bitmap.CompressFormat.JPEG.toString().toLowerCase();
        }
        switch (frameImageResultType) {
            case Constants.FrameResultType.DATA_URL:
                frameImage = buildDataURL(frameBase64, compressFormat);
                break;
            case Constants.FrameResultType.BASE64_STRING:
            default:
                frameImage = frameBase64;
                break;
        }
        return frameImage;
    }

    public String readBase64FromFile(@NonNull String fileName) throws IOException {
        File file = new File(appContext.getCacheDir(), fileName);
        byte[] bytes = new byte[(int) file.length()];
        DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file));
        dataInputStream.readFully(bytes);
        dataInputStream.close();
        return Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    @NonNull
    private static String buildDataURL(String base64Data, @NonNull String compressFormat) {
        String base = "data:image/%s;base64,<%s>";
        String format = compressFormat.toString().toLowerCase(Locale.ROOT);
        return String.format(base, format, base64Data);
    }
}
