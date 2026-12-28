package lostfound.model;

import java.time.LocalDateTime;

public class Notification {
    private int id;
    private String type;
    private String message;
    private Integer relatedReportId;
    private Integer relatedClaimId;
    private boolean read;
    private LocalDateTime createdAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Integer getRelatedReportId() { return relatedReportId; }
    public void setRelatedReportId(Integer v) { this.relatedReportId = v; }
    public Integer getRelatedClaimId() { return relatedClaimId; }
    public void setRelatedClaimId(Integer v) { this.relatedClaimId = v; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
}
