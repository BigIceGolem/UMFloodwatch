package my.edu.um.Umfloodwatch;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.location.Location;
import android.location.LocationManager;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.location.LocationManagerCompat;
import androidx.fragment.app.Fragment;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import android.content.Intent;
/** Take a photo of a drain, add details and save the report. */
public class ReportFragment extends Fragment {

    private String pendingPath;   // file the camera is writing to
    private String photoPath;     // last photo actually taken
    private Double latitude;
    private Double longitude;
    private Bitmap photoBitmap;

    // Opens the phone's camera app
    private final ActivityResultLauncher<Uri> takePhoto = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), saved -> {
                if (saved) {
                    photoPath = pendingPath;
                    showPhoto();
                }
            });

    // Asks the user for location permission
    private final ActivityResultLauncher<String[]> askLocation = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (result.containsValue(true)) {
                    findLocation();
                } else {
                    showMessage("Location permission is needed to submit a report");
                }
            });
    private final ActivityResultLauncher<String[]> pickPhoto = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                File folder = new File(requireContext().getFilesDir(), "photos");
                folder.mkdirs();
                File file = new File(folder, "drain_" + System.currentTimeMillis() + ".jpg");
                try (InputStream in = requireContext().getContentResolver().openInputStream(uri);
                     java.io.OutputStream out = new java.io.FileOutputStream(file)) {
                    byte[] buffer = new byte[8192];
                    int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                    photoPath = file.getAbsolutePath();
                    showPhoto();
                } catch (IOException e) {
                    showMessage("Could not open that picture");
                }
            });

    public ReportFragment() {
        super(R.layout.fragment_report);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedState) {
        if (savedState != null) {
            pendingPath = savedState.getString("pendingPath");
            photoPath = savedState.getString("photoPath");
            if (savedState.containsKey("latitude")) {
                latitude = savedState.getDouble("latitude");
                longitude = savedState.getDouble("longitude");
            }
        }

        view.findViewById(R.id.button_photo).setOnClickListener(v -> openCamera());
        view.findViewById(R.id.button_photo).setOnLongClickListener(v -> {
            pickPhoto.launch(new String[]{"image/*"});
            return true;
        });
        view.findViewById(R.id.button_location).setOnClickListener(v -> requestLocation());
        view.findViewById(R.id.button_submit).setOnClickListener(v -> submit());

        showPhoto();
        showLocation();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("pendingPath", pendingPath);
        outState.putString("photoPath", photoPath);
        if (latitude != null) {
            outState.putDouble("latitude", latitude);
            outState.putDouble("longitude", longitude);
        }
    }

    // ---------- Photo ----------

    private Uri uriFor(String path) {
        return FileProvider.getUriForFile(requireContext(),
                requireContext().getPackageName() + ".fileprovider", new File(path));
    }

    private void openCamera() {
        File folder = new File(requireContext().getFilesDir(), "photos");
        if (!folder.exists() && !folder.mkdirs()) {
            showMessage("Could not create the photo folder");
            return;
        }
        pendingPath = new File(folder, "drain_" + System.currentTimeMillis() + ".jpg")
                .getAbsolutePath();
        try {
            takePhoto.launch(uriFor(pendingPath));
        } catch (ActivityNotFoundException e) {
            showMessage("No camera app found");
        }
    }

    /** Shows a smaller copy of the photo, turned the right way up. */
    private void showPhoto() {
        View view = getView();
        if (view == null || photoPath == null) return;

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;          // only read the size first
        BitmapFactory.decodeFile(photoPath, options);
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1600) {
            options.inSampleSize *= 2;
        }
        options.inJustDecodeBounds = false;
        Bitmap bitmap = BitmapFactory.decodeFile(photoPath, options);
        if (bitmap == null) return;

        int degrees = 0;
        try (InputStream in = requireContext().getContentResolver()
                .openInputStream(uriFor(photoPath))) {
            int orientation = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) degrees = 90;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_180) degrees = 180;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_270) degrees = 270;
        } catch (IOException e) {
            // Keep the photo as it is
        }
        if (degrees != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            bitmap = Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        }
        photoBitmap = bitmap;
        ((ImageView) view.findViewById(R.id.image_photo)).setImageBitmap(bitmap);
    }

    // ---------- Location ----------

    private boolean hasPermission(String permission) {
        return ContextCompat.checkSelfPermission(requireContext(), permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocation() {
        if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                || hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            findLocation();
        } else {
            askLocation.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    @SuppressWarnings("MissingPermission") // permission is checked before this is called
    private void findLocation() {
        LocationManager manager = (LocationManager)
                requireContext().getSystemService(Context.LOCATION_SERVICE);

        String provider = null;
        if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            provider = LocationManager.NETWORK_PROVIDER;
        } else if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                && hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
            provider = LocationManager.GPS_PROVIDER;
        }
        if (provider == null) {
            showMessage("Please turn on location");
            return;
        }

        showMessage("Getting location...");
        LocationManagerCompat.getCurrentLocation(manager, provider, (CancellationSignal) null,
                ContextCompat.getMainExecutor(requireContext()), (Location location) -> {
                    if (!isAdded()) return;
                    if (location == null) {
                        showMessage("Could not get location, try again");
                        return;
                    }
                    latitude = location.getLatitude();
                    longitude = location.getLongitude();
                    showLocation();
                });
    }

    private void showLocation() {
        View view = getView();
        if (view == null || latitude == null) return;
        TextView text = view.findViewById(R.id.text_location);
        text.setText(String.format(java.util.Locale.US, "%.5f, %.5f", latitude, longitude));
    }

    // ---------- Submit ----------

    private void submit() {
        if (!LoginActivity.isLoggedIn()) {
            showMessage("Log in with your Siswamail to submit");
            startActivity(new Intent(requireContext(), LoginActivity.class));
            return;
        }

        View view = requireView();
        EditText nameInput = view.findViewById(R.id.input_location_name);
        EditText descriptionInput = view.findViewById(R.id.input_description);
        String name = nameInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();

        if (photoPath == null) {
            showMessage("Take a photo first");
            return;
        }
        if (name.isEmpty()) {
            nameInput.setError("Enter a location name");
            return;
        }
        if (latitude == null) {
            showMessage("Tap \"Use my location\" first");
            return;
        }

        Button submitButton = view.findViewById(R.id.button_submit);
        submitButton.setEnabled(false);   // stops double submissions

        String status = Report.UNSURE;
        try {
            DrainClassifier classifier = new DrainClassifier(requireContext());
            DrainCheckResult result = classifier.classify(photoBitmap);
            classifier.close();
            if (result.status != DrainCheckResult.Status.UNSURE
                    && result.rawLabel.equalsIgnoreCase("Not Drain")) {
                showMessage("That doesn't look like a drain. Please retake the photo");
                submitButton.setEnabled(true);
                return;
            }
            if (result.status == DrainCheckResult.Status.BLOCKED) status = Report.BLOCKED;
            if (result.status == DrainCheckResult.Status.CLEAR) status = Report.CLEAR;
            showMessage("AI: " + result.rawLabel + " (" + Math.round(result.confidence * 100) + "%)");
        } catch (Exception e) {
            android.util.Log.e("ReportFragment", "AI check failed", e);
            showMessage("AI check failed");
        }

        Report report = new Report(status, name, description,
                uriFor(photoPath).toString(), latitude, longitude);

        ReportRepository.getInstance(requireContext()).addReport(report, id -> {
            if (!isAdded() || getView() == null) return;
            getView().findViewById(R.id.button_submit).setEnabled(true);
            if (id == -1) {
                showMessage("Could not save the report");
                return;
            }
            showMessage("Report saved");
            clearForm();
        });
    }

    private void clearForm() {
        View view = requireView();
        photoPath = null;
        latitude = null;
        longitude = null;
        ((ImageView) view.findViewById(R.id.image_photo)).setImageDrawable(null);
        ((EditText) view.findViewById(R.id.input_location_name)).setText("");
        ((EditText) view.findViewById(R.id.input_description)).setText("");
        ((TextView) view.findViewById(R.id.text_location)).setText("No location yet");
    }

    private void showMessage(String message) {
        Context context = getContext();
        if (context != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}