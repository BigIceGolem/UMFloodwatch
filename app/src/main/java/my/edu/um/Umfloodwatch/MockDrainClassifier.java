package my.edu.um.Umfloodwatch;

import android.graphics.Bitmap;

public class MockDrainClassifier implements DrainClassifierApi {
    @Override
    public DrainCheckResult classify(Bitmap bitmap) {
        long start = System.currentTimeMillis();
        return new DrainCheckResult(
                DrainCheckResult.Status.UNSURE,
                "mock",
                0.50f,
                System.currentTimeMillis() - start
        );
    }

    @Override
    public void close() {
    }
}
