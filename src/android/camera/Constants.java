package io.appery.mlcordovaplugin.objectdetection.camera;

public final class Constants {
    public static final String RESULT_KEY = "result_key";
    public static final String CAPTURED_FRAME_KEY = "captured_frame_key";
    public static final String TERMINATION_KEY = "termination_key";

    public final static class FrameResultType {
        public static final int BASE64_STRING = 0;
        public static final int DATA_URL = 1;
    }

    public final static class ArgsIndex {
        public final static class CameraDirection {
            public static final int FACE_DETECTION = 12;
            public static final int OBJECT_DETECTION = 9;
            public static final int POSE_DETECTION = 6;
            public static final int IMAGE_LABELING = 5;
        }
    }
}
