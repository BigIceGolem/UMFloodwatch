package my.edu.um.Umfloodwatch;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.Fragment;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsDisplay;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class MapFragment extends Fragment {
    static final String UNKNOWN = "Unknown";

    // Where the map is looking. Starts at UM campus, then follows the user.
    private double latitude = 3.1219;
    private double longitude = 101.6579;
    private double zoom = 15;

    private MapView map;
    // Null until a forecast arrives, and stays null if it could not be fetched.
    private Double rainMm;
    private final List<DrainSpot> spots = new ArrayList<>();

    public MapFragment() {
        super(R.layout.fragment_map);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Must run before the map is created. Also tells OpenStreetMap which app is asking.
        Context context = requireContext();
        Configuration.getInstance().load(context,
                context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        if (savedInstanceState != null) {
            latitude = savedInstanceState.getDouble("latitude");
            longitude = savedInstanceState.getDouble("longitude");
            zoom = savedInstanceState.getDouble("zoom");
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView rainText = view.findViewById(R.id.tvMapRain);
        TextView rainDetail = view.findViewById(R.id.tvMapRainDetail);

        TextView credit = view.findViewById(R.id.tvMapCredit);
        credit.setText(HtmlCompat.fromHtml(
                "© <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap contributors</a>",
                HtmlCompat.FROM_HTML_MODE_LEGACY));
        credit.setMovementMethod(LinkMovementMethod.getInstance());

        map = view.findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setTilesScaledToDpi(true);
        map.setMultiTouchControls(true);
        // Keep the zoom buttons clear of the map credit.
        map.getZoomController().getDisplay().setPositions(false,
                CustomZoomButtonsDisplay.HorizontalPosition.RIGHT,
                CustomZoomButtonsDisplay.VerticalPosition.CENTER);
        map.getController().setZoom(zoom);
        map.getController().setCenter(new GeoPoint(latitude, longitude));
        showMarkers();

        ReportRepository.getInstance(requireContext()).getAllReports(reports -> {
            // The user may have left this tab while reports were loading.
            if (getView() != view || reports == null) return;
            spots.clear();
            for (Report r : reports) {
                spots.add(0, new DrainSpot(r.getLocationName(), r.getLatitude(), r.getLongitude(),
                        r.getDrainStatus(), r.getDescription()));
            }
            showMarkers();
        });

        WeatherService.getNext3HoursRainMm((rain, fromFallback) -> {
            // The user may have left this tab while the forecast was loading.
            if (getView() != view) return;
            rainMm = fromFallback ? null : rain;
            if (fromFallback) {
                rainText.setText("Forecast unavailable");
                rainDetail.setText("Flood risk is unknown for now");
            } else {
                rainText.setText(String.format(Locale.US, "%.1f mm of rain", rain));
                rainDetail.setText("Next 3 hours at UM");
            }
            showMarkers();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    public void onPause() {
        latitude = map.getMapCenter().getLatitude();
        longitude = map.getMapCenter().getLongitude();
        zoom = map.getZoomLevelDouble();
        map.onPause();
        super.onPause();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putDouble("latitude", latitude);
        outState.putDouble("longitude", longitude);
        outState.putDouble("zoom", zoom);
    }

    @Override
    public void onDestroyView() {
        map = null;
        super.onDestroyView();
    }

    private void showMarkers() {
        map.getOverlays().clear();
        for (DrainSpot spot : spots) {
            Drawable pin = ContextCompat.getDrawable(requireContext(), R.drawable.ic_map_pin).mutate();
            pin.setTint(ContextCompat.getColor(requireContext(), riskColour(riskFor(spot))));

            Marker marker = new Marker(map);
            marker.setPosition(new GeoPoint(spot.latitude, spot.longitude));
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setIcon(pin);
            marker.setOnMarkerClickListener((tapped, mapView) -> openDetails(spot));
            map.getOverlays().add(marker);
        }
        map.invalidate();
    }

    private boolean openDetails(DrainSpot spot) {
        // Ignore a second tap while the sheet is already open.
        if (getChildFragmentManager().findFragmentByTag(ReportDetailsSheet.TAG) != null
                || getChildFragmentManager().isStateSaved()) {
            return true;
        }
        ReportDetailsSheet.create(spot.locationName, spot.label, spot.note, riskFor(spot), rainMm)
                .show(getChildFragmentManager(), ReportDetailsSheet.TAG);
        return true;
    }

    private String riskFor(DrainSpot spot) {
        return rainMm == null ? UNKNOWN : RiskCalculator.riskLevel(spot.label, rainMm);
    }

    /** Colour resource for a risk level, shared with the details panel. */
    static int riskColour(String risk) {
        switch (risk) {
            case RiskCalculator.HIGH: return R.color.risk_high;
            case RiskCalculator.MEDIUM: return R.color.risk_medium;
            case RiskCalculator.LOW: return R.color.risk_low;
            default: return R.color.risk_unknown;
        }
    }


    private static class DrainSpot {
        final String locationName;
        final double latitude;
        final double longitude;
        final String label;
        final String note;

        DrainSpot(String locationName, double latitude, double longitude, String label, String note) {
            this.locationName = locationName;
            this.latitude = latitude;
            this.longitude = longitude;
            this.label = label;
            this.note = note;
        }
    }
}
