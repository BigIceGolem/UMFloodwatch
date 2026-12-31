package my.edu.um.Umfloodwatch;

/** One drain report submitted by a user. */
public class Report {
    public static final String BLOCKED = "blocked";
    public static final String CLEAR = "clear";
    public static final String UNSURE = "unsure";

    private final long id;              // 0 = not saved yet
    private final String drainStatus;   // BLOCKED, CLEAR or UNSURE
    private final String locationName;
    private final String description;
    private final String photoUri;      // may be null
    private final double latitude;
    private final double longitude;
    private final long createdAt;       // milliseconds since 1970

    /** Use this for a new report from the form. */
    public Report(String drainStatus, String locationName, String description,
                  String photoUri, double latitude, double longitude) {
        this(0, drainStatus, locationName, description, photoUri,
                latitude, longitude, System.currentTimeMillis());
    }

    /** Used when reading a saved report from the database. */
    public Report(long id, String drainStatus, String locationName, String description,
                  String photoUri, double latitude, double longitude, long createdAt) {
        this.id = id;
        this.drainStatus = drainStatus;
        this.locationName = locationName;
        this.description = description;
        this.photoUri = photoUri;
        this.latitude = latitude;
        this.longitude = longitude;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getDrainStatus() { return drainStatus; }
    public String getLocationName() { return locationName; }
    public String getDescription() { return description; }
    public String getPhotoUri() { return photoUri; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public long getCreatedAt() { return createdAt; }
}