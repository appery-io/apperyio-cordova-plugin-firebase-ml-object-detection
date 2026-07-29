package io.appery.mlcordovaplugin.objectdetection;

import androidx.annotation.NonNull;

public enum DetectionMode {
    FACE_DETECTION("FACE_DETECTION"),
    BARCODE_SCANNING("BARCODE_SCANNING"),
    POSE_DETECTION("POSE_DETECTION"),
    OBJECT_DETECTION("OBJECT_DETECTION"),
    LABEL_RECOGNITION("LABEL_RECOGNITION"),
    TEXT_RECOGNITION("TEXT_RECOGNITION"),
    SELFIE_SEGMENTATION("SELFIE_SEGMENTATION");

    private final String name;

    DetectionMode(String name) {
        this.name = name;
    }

    @NonNull
    @Override
    public String toString() {
        return this.name;
    }

    public static boolean contains(String value) {
        for (DetectionMode mode : DetectionMode.values()) {
            if (mode.name().equals(value)) {
                return true;
            }
        }
        return false;
    }
}
