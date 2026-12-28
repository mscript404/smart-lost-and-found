package lostfound.json;

import java.util.List;

// the JSON shape of one report; private fields (verification answer, photo path) are never exported
public class ReportDto {
    public Integer reportId;
    public String reportType;          // LOST or FOUND
    public String title;
    public String description;
    public String category;            // category name, not id
    public String color;
    public String brand;
    public String distinguishingFeatures;
    public String locationDescription;
    public String eventDate;           // ISO yyyy-MM-dd
    public String reportStatus;        // OPEN, CLAIMED, ...
    public String createdAt;           // ISO timestamp
    public List<Integer> possibleMatchIds;   // matches already recorded for this lost report (null for found reports)
}