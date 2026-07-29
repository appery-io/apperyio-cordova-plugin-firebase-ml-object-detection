package io.appery.mlcordovaplugin.objectdetection;

import android.graphics.Rect;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Created by Evgenia Grinkevich on 05, March, 2020
 **/
class BoundingBox {

    private static final String JSON_KEY_LEFT = "left";
    private static final String JSON_KEY_RIGHT = "right";
    private static final String JSON_KEY_TOP = "top";
    private static final String JSON_KEY_BOTTOM = "bottom";

    private final Rect rect;

    BoundingBox(Rect rect) {
        this.rect = rect;
    }

    JSONObject toJsonObject() throws JSONException {
        JSONObject boundingBox = new JSONObject();
        boundingBox.put(JSON_KEY_LEFT, rect.left);
        boundingBox.put(JSON_KEY_RIGHT, rect.right);
        boundingBox.put(JSON_KEY_TOP, rect.top);
        boundingBox.put(JSON_KEY_BOTTOM, rect.bottom);
        return boundingBox;
    }

}
