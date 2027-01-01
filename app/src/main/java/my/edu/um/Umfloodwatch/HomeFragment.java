package my.edu.um.Umfloodwatch;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import java.util.Locale;

public class HomeFragment extends Fragment {
    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView risk = view.findViewById(R.id.tvRisk);
        TextView detail = view.findViewById(R.id.tvDetail);

        ReportRepository.getInstance(requireContext()).hasRecentBlockedReport(24, blocked -> {
            // The user may have left this tab while loading.
            if (getView() != view) return;

            WeatherService.getNext3HoursRainMm((rainMm, fromFallback) -> {
                if (getView() != view) return;

                String drains;
                if (blocked == null) {
                    drains = "Drain reports could not be read.";
                } else if (blocked) {
                    drains = "A blocked drain was reported in the last 24 hours.";
                } else {
                    drains = "No blocked drains reported in the last 24 hours.";
                }

                if (fromFallback) {
                    risk.setText("Forecast unavailable");
                    detail.setText("Check your internet connection.\n" + drains);
                } else {
                    String level = RiskCalculator.riskLevel(blocked != null && blocked, rainMm);
                    risk.setText((blocked == null ? "Rain-only risk: " : "Flood risk: ") + level);
                    detail.setText(String.format(Locale.US, "%.1f mm forecast in the next 3 hours.\n", rainMm) + drains);
                }
            });
        });
    }
}