package lostfound.model;

import java.time.LocalDate;

public class ReportFilter {
    public String type;          // Report.LOST or Report.FOUND
    public Integer userId;       // only this user's reports
    public Integer categoryId;
    public ReportStatus status;
    public String keyword;
    public String color;
    public String location;
    public LocalDate from;
    public LocalDate to;
}