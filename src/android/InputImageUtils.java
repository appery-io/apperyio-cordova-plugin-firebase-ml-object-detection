package io.appery.mlcordovaplugin.objectdetection;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.common.InputImage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.Buffer;

/**
 * Created by Maxim Balyaba on 4/7/2021
 */
public class InputImageUtils {

    public static InputImage getImage(Context context, String filePathOrBase64Content, boolean useBase64) throws IOException {
        if (useBase64){
            byte[] decodedString = Base64.decode(filePathOrBase64Content, Base64.DEFAULT);
            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
            return InputImage.fromBitmap(decodedByte, 0);
        } else {
            return InputImage.fromFilePath(context, Uri.parse(filePathOrBase64Content));
        }
    }

    public static String writeToBase64(@NonNull Buffer buffer, int width, int height)
            throws IOException {
        byte[] bitmapdata = getBitmapData(buffer, width, height);
        return Base64.encodeToString(bitmapdata, Base64.DEFAULT);
    }

    @NonNull
    public static byte[] getBitmapData(@NonNull Buffer buffer, int width, int height) {
        buffer.rewind();
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.copyPixelsFromBuffer(buffer);
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 0 /*ignored for PNG*/, outStream);
        return outStream.toByteArray();
    }
}
