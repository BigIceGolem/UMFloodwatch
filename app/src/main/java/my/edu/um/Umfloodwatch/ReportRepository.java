package my.edu.um.Umfloodwatch;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Saves and reads drain reports in a local SQLite database. */
public class ReportRepository {
    private static final String TAG = "ReportRepository";
    private static final String TABLE = "reports";

    private static ReportRepository instance;

    private final DbHelper helper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface Callback<T> {
        void onResult(T result);
    }

    public static synchronized ReportRepository getInstance(Context context) {
        if (instance == null) {
            instance = new ReportRepository(context.getApplicationContext());
        }
        return instance;
    }

    private ReportRepository(Context context) {
        helper = new DbHelper(context);
    }

    /** Returns the new report's id, or -1 if saving failed. */
    public void addReport(Report report, Callback<Long> callback) {
        executor.execute(() -> {
            long id = -1;
            try {
                ContentValues values = new ContentValues();
                values.put("drain_status", report.getDrainStatus());
                values.put("location_name", report.getLocationName());
                values.put("description", report.getDescription());
                values.put("photo_uri", report.getPhotoUri());
                values.put("latitude", report.getLatitude());
                values.put("longitude", report.getLongitude());
                values.put("created_at", report.getCreatedAt());
                id = helper.getWritableDatabase().insert(TABLE, null, values);
            } catch (Exception e) {
                Log.e(TAG, "Could not save report", e);
            }
            final long result = id;
            mainHandler.post(() -> callback.onResult(result));
        });
    }

    /** All reports, newest first. Returns null if reading failed. */
    public void getAllReports(Callback<List<Report>> callback) {
        executor.execute(() -> {
            List<Report> reports = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().query(
                    TABLE, null, null, null, null, null, "created_at DESC")) {
                while (c.moveToNext()) {
                    reports.add(new Report(
                            c.getLong(c.getColumnIndexOrThrow("id")),
                            c.getString(c.getColumnIndexOrThrow("drain_status")),
                            c.getString(c.getColumnIndexOrThrow("location_name")),
                            c.getString(c.getColumnIndexOrThrow("description")),
                            c.getString(c.getColumnIndexOrThrow("photo_uri")),
                            c.getDouble(c.getColumnIndexOrThrow("latitude")),
                            c.getDouble(c.getColumnIndexOrThrow("longitude")),
                            c.getLong(c.getColumnIndexOrThrow("created_at"))));
                }
            } catch (Exception e) {
                Log.e(TAG, "Could not read reports", e);
                reports = null;
            }
            final List<Report> result = reports;
            mainHandler.post(() -> callback.onResult(result));
        });
    }

    /** True if a "blocked" report was made in the last few hours. Null if reading failed. */
    public void hasRecentBlockedReport(int hours, Callback<Boolean> callback) {
        executor.execute(() -> {
            Boolean found = null;
            try {
                long since = System.currentTimeMillis() - hours * 60L * 60L * 1000L;
                long count = DatabaseUtils.queryNumEntries(
                        helper.getReadableDatabase(), TABLE,
                        "drain_status = ? AND created_at >= ?",
                        new String[]{Report.BLOCKED, String.valueOf(since)});
                found = count > 0;
            } catch (Exception e) {
                Log.e(TAG, "Could not check reports", e);
            }
            final Boolean result = found;
            mainHandler.post(() -> callback.onResult(result));
        });
    }

    private static class DbHelper extends SQLiteOpenHelper {
        DbHelper(Context context) {
            super(context, "floodwatch.db", null, 1);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE " + TABLE + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "drain_status TEXT NOT NULL CHECK (drain_status IN ('blocked','clear','unsure')), "
                    + "location_name TEXT NOT NULL, "
                    + "description TEXT, "
                    + "photo_uri TEXT, "
                    + "latitude REAL NOT NULL, "
                    + "longitude REAL NOT NULL, "
                    + "created_at INTEGER NOT NULL)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE);
            onCreate(db);
        }
    }
}