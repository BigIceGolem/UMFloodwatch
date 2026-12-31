package my.edu.um.Umfloodwatch;
import android.graphics.Bitmap;

public interface DrainClassifierApi {
    DrainCheckResult classify(Bitmap bitmap);
    void close();
}
