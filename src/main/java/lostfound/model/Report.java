package lostfound.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public abstract class Report {
    public static final String LOST = "LOST";
    public static final String FOUND = "FOUND";

    private int id;
    private int userId;
    private Category category;
    private String title;
    private String description;
    private String color;
    private String brand;
    private String distinguishingFeatures;
    private String locationDescription;
    private LocalDate eventDate;
    private String photoPath;
    private ReportStatus status = ReportStatus.OPEN; //initially set open when created
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public abstract String getType();
    public abstract String getDateLabel();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getDistinguishingFeatures() { return distinguishingFeatures; }
    public void setDistinguishingFeatures(String f) { this.distinguishingFeatures = f; }
    public String getLocationDescription() { return locationDescription; }
    public void setLocationDescription(String l) { this.locationDescription = l; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
    public ReportStatus getStatus() { return status; }
    public void setStatus(ReportStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}