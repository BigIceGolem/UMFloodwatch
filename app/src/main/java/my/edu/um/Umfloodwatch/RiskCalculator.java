package my.edu.um.Umfloodwatch;

public class RiskCalculator {
        public static final String LOW = "Low";
        public static final String MEDIUM = "Medium";
        public static final String HIGH = "High";

        public static String riskLevel(String label, double rainMm) {
            boolean blocked = "blocked".equalsIgnoreCase(label);
            return riskLevel(blocked, rainMm);
        }

        public static String riskLevel(boolean blocked, double rainMm) {

            if (blocked && rainMm >= 20.0 ) {
                return HIGH;
            }
            if ((blocked && rainMm >= 5.0) || rainMm >= 40.0) {
                return MEDIUM;
            }
            return LOW;
        }

        public static String reason(String label, double rainMm) {
            boolean blocked = "blocked".equalsIgnoreCase(label);
            String level = riskLevel(blocked, rainMm);
            String drainState = blocked ? "blocked drain" : ("unsure".equalsIgnoreCase(label) ? "unsure drain status" : "clear drain");
            return level + "risk alert: " + drainState + " with " + rainMm + " mm forecast rain in the next 3 hours.";
        }
}
