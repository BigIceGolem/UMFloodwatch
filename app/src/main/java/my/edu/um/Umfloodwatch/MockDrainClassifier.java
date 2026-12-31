package my.edu.um.Umfloodwatch;
import android.graphics.Bitmap;
import android.os.SystemClock;

public class MockDrainClassifier implements DrainClassifierApi{
    @Override
    public DrainCheckResult classify(Bitmap bitmap) {
        long start = SystemClock.elapsedRealtime();
        return new DrainCheckResult(
                DrainCheckResult.Status.UNSURE,
                "mock",
                0.50f,
                SystemClock.elapsedRealtime() - start
        );
    }

    @Override
    public void close() {
    }
}
