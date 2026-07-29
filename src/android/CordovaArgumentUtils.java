package io.appery.mlcordovaplugin.objectdetection;

import org.json.JSONArray;
import org.json.JSONException;

/**
 * Created by Maxim Balyaba on 4/12/2021
 */
public class CordovaArgumentUtils {

    public static String getString(final JSONArray args, int index) throws JSONException {
        return CordovaArgumentUtils.getString(args, index, null);
    }

    public static String getString(final JSONArray args, int index, String defaultValue) throws JSONException {
        Object o = args.get(index);
        if(o instanceof String && o != null)
            return (String) o;
        else
            return defaultValue;
    }

}
