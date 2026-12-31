package my.edu.um.Umfloodwatch;

import org.junit.Test;

import static org.junit.Assert.*;

public class ExampleUnitTest {
    @Test
    public void addition_isCorrect() {
        assertEquals(4, 2 + 2);
    }

    @Test
    public void mockDrainClassifier_returnsUnsureStatus() {
        MockDrainClassifier classifier = new MockDrainClassifier();
        DrainCheckResult result = classifier.classify(null);
        assertNotNull(result);
        assertEquals(DrainCheckResult.Status.UNSURE, result.status);
        assertEquals("mock", result.rawLabel);
        assertEquals(0.50f, result.confidence, 0.001f);
    }

    @Test
    public void riskCalculator_evaluatesCorrectLevels() {
        assertEquals(RiskCalculator.HIGH, RiskCalculator.riskLevel("blocked", 25.0));
        assertEquals(RiskCalculator.MEDIUM, RiskCalculator.riskLevel("blocked", 10.0));
        assertEquals(RiskCalculator.LOW, RiskCalculator.riskLevel("blocked", 2.0));
        assertEquals(RiskCalculator.MEDIUM, RiskCalculator.riskLevel("clear", 45.0));
        assertEquals(RiskCalculator.LOW, RiskCalculator.riskLevel("clear", 10.0));
    }
}