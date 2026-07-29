package io.appery.mlcordovaplugin.objectdetection;

import androidx.annotation.NonNull;

import java.util.concurrent.ConcurrentHashMap;

public class Recognizers {
    private final ConcurrentHashMap<String, Recognizer> recognizers = new ConcurrentHashMap<>();
    private final RecognizerFactory recognizerFactory = new RecognizerFactory();

    @NonNull
    public Recognizer getRecognizer(String className) {
        Recognizer recognizer = recognizers.get(className);
        if (recognizer == null) {
            recognizer = recognizerFactory.create(className);
            addRecognizer(recognizer);
        }
        return recognizer;
    }

    public void releaseAll() {
        for (Recognizer recognizer: recognizers.values()) {
            recognizer.release();
        }
    }

    private void addRecognizer(Recognizer recognizer) {
        recognizers.put(recognizer.getClassName(), recognizer);
    }

    private static class RecognizerFactory {
        private static final String OBJECT_RECOGNIZER_TYPE = ObjectRecognizer.class.getName();

        @NonNull
        private Recognizer create(@NonNull String type) {
            return new ObjectRecognizer();
        }
    }
}
