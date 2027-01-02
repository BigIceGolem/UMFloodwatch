package my.edu.um.Umfloodwatch;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.Locale;
import android.content.Intent;
import android.widget.Button;
import com.google.firebase.auth.FirebaseAuth;

public class HomeFragment extends Fragment {
    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView risk = view.findViewById(R.id.tvRisk);
        TextView detail = view.findViewById(R.id.tvDetail);
        view.findViewById(R.id.btnReport).setOnClickListener(v ->
                ((BottomNavigationView) requireActivity().findViewById(R.id.bottom_nav))
                        .setSelectedItemId(R.id.DestReport));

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
                    TextViewCompat.setCompoundDrawableTintList(risk, ColorStateList.valueOf(
                            ContextCompat.getColor(requireContext(), MapFragment.riskColour(level))));
                    detail.setText(String.format(Locale.US, "%.1f mm forecast in the next 3 hours.\n", rainMm) + drains);
                }
            });
        });
    }
    @Override
    public void onResume() {
        super.onResume();
        updateAccountButton();
    }

    /** Shows "Log out" when logged in, otherwise "Log in". */
    private void updateAccountButton() {
        Button account = requireView().findViewById(R.id.btnAccount);
        boolean loggedIn = LoginActivity.isLoggedIn();
        account.setText(loggedIn ? "Log out" : "Log in");
        account.setOnClickListener(v -> {
            if (loggedIn) {
                FirebaseAuth.getInstance().signOut();
                updateAccountButton();
            } else {
                startActivity(new Intent(requireContext(), LoginActivity.class));
            }
        });
    }
}