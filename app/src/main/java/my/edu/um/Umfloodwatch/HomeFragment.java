package my.edu.um.Umfloodwatch;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class HomeFragment extends Fragment {
    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView risk = view.findViewById(R.id.tvRisk);
        TextView detail = view.findViewById(R.id.tvDetail);

        WeatherService.getNext3HoursRainMm((rainMm, fromFallback) -> {
            if (fromFallback) {
                risk.setText("Forecast unavailable");
                detail.setText("Check your internet connection.");
            } else {
                risk.setText("Rain-only risk: " + RiskCalculator.riskLevel(false, rainMm));
                detail.setText(rainMm + " mm forecast in the next 3 hours. Drain reports are not included yet.");
            }
        });
    }
}