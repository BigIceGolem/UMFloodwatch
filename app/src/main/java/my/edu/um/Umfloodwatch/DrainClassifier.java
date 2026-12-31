package my.edu.um.Umfloodwatch;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.os.SystemClock;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DrainClassifier implements DrainClassifierApi {
    private static final String MODEL_FILE = "drain_model.tflite";
    private static final String LABELS_FILE = "labels.txt";
    private static final int INPUT_SIZE = 224;
    private static final float CONFIDENCE_THRESHOLD = 0.70f;

    private final Interpreter interpreter;
    private final List<String> labels;
    private final ByteBuffer inputBuffer;

    public DrainClassifier(Context context) throws IOException {
        MappedByteBuffer modelBuffer = loadModelFile(context, MODEL_FILE);
        this.interpreter = new Interpreter(modelBuffer);
        this.labels = loadLabels(context, LABELS_FILE);
        this.inputBuffer = ByteBuffer.allocateDirect(4 * INPUT_SIZE * INPUT_SIZE * 3);
        this.inputBuffer.order(ByteOrder.nativeOrder());
    }

    @Override
    public DrainCheckResult classify(Bitmap bitmap) {
        long start = SystemClock.elapsedRealtime();

        Bitmap scaled = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true);
        fillInputBuffer(scaled);

        float[][] output = new float[1][labels.size()];
        interpreter.run(inputBuffer, output);

        int bestIdx = 0;
        float bestProb = output[0][0];
        for (int i = 1; i < output[0].length; i++) {
            if (output[0][i] > bestProb) {
                bestProb = output[0][i];
                bestIdx = i;
            }
        }

        String rawLabel = bestIdx < labels.size() ? labels.get(bestIdx) : "unknown";
        String normalized = rawLabel.toLowerCase(Locale.ROOT);

        DrainCheckResult.Status status;
        if (bestProb < CONFIDENCE_THRESHOLD) {
            status = DrainCheckResult.Status.UNSURE;
        } else if (normalized.contains("block")) {
            status = DrainCheckResult.Status.BLOCKED;
        } else {
            status = DrainCheckResult.Status.CLEAR;
        }

        long elapsed = SystemClock.elapsedRealtime() - start;
        return new DrainCheckResult(status, rawLabel, bestProb, elapsed);
    }

    @Override
    public void close() {
        interpreter.close();
    }

    private void fillInputBuffer(Bitmap bitmap) {
        inputBuffer.rewind();
        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];
        bitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE);

        for (int pixel : pixels) {
            float r = (((pixel >> 16) & 0xFF) / 127.5f) - 1.0f;
            float g = (((pixel >> 8) & 0xFF) / 127.5f) - 1.0f;
            float b = ((pixel & 0xFF) / 127.5f) - 1.0f;
            inputBuffer.putFloat(r);
            inputBuffer.putFloat(g);
            inputBuffer.putFloat(b);
        }
    }

    private MappedByteBuffer loadModelFile(Context context, String fileName) throws IOException {
        AssetFileDescriptor fileDescriptor = context.getAssets().openFd(fileName);
        try (FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor())) {
            FileChannel fileChannel = inputStream.getChannel();
            long startOffset = fileDescriptor.getStartOffset();
            long declaredLength = fileDescriptor.getDeclaredLength();
            return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
        }
    }

    private List<String> loadLabels(Context context, String fileName) throws IOException {
        List<String> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(context.getAssets().open(fileName)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    int spaceIdx = trimmed.indexOf(' ');
                    if (spaceIdx > 0 && trimmed.substring(0, spaceIdx).matches("\\d+")) {
                        trimmed = trimmed.substring(spaceIdx + 1).trim();
                    }
                    result.add(trimmed);
                }
            }
        }
        return result;
    }
}
