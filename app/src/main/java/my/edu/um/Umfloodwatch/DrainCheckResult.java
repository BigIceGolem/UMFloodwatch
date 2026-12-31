package my.edu.um.Umfloodwatch;

public class DrainCheckResult {
    public enum Status {
        CLEAR,
        BLOCKED,
        UNSURE
    }

    public final Status status;
    public final String rawLabel;
    public final float confidence;
    public final long inferenceMs;

    public DrainCheckResult(Status status, String rawLabel, float confidence, long inferenceMs) {
        this.status = status;
        this.rawLabel = rawLabel;
        this.confidence = confidence;
        this.inferenceMs = inferenceMs;
    }
}
