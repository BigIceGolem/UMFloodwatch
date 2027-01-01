package my.edu.um.Umfloodwatch;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.Locale;

/** Slides up from the bottom of the map when a marker is tapped. */
public class ReportDetailsSheet extends BottomSheetDialogFragment {
    static final String TAG = "report_details";

    /** rainMm is null when the forecast is unavailable. */
    static ReportDetailsSheet create(String place, String label, String note, String risk,
                                     @Nullable Double rainMm) {
        Bundle args = new Bundle();
        args.putString("place", place);
        args.putString("risk", risk);
        args.putString("why", "Drain: " + label + "\n" + (rainMm == null
                ? "Rain: forecast unavailable"
                : String.format(Locale.US, "Rain: %.1f mm forecast in the next 3 hours", rainMm)));
        args.putString("note", note);
        ReportDetailsSheet sheet = new ReportDetailsSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_report_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = requireArguments();
        ((TextView) view.findViewById(R.id.tvReportPlace)).setText(args.getString("place"));
        String risk = args.getString("risk", MapFragment.UNKNOWN);
        TextView riskView = view.findViewById(R.id.tvReportRisk);
        riskView.setText(risk + " risk");
        TextViewCompat.setCompoundDrawableTintList(riskView, ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), MapFragment.riskColour(risk))));
        ((TextView) view.findViewById(R.id.tvReportWhy)).setText(args.getString("why"));

        String note = args.getString("note", "");
        TextView noteView = view.findViewById(R.id.tvReportNote);
        noteView.setText("Note: " + note);
        noteView.setVisibility(note.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
