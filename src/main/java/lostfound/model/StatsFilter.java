package lostfound.model;

import java.time.LocalDate;

// what the dashboard asks for; a field left null means "do not filter on this"
public class StatsFilter {
    public Integer userId;        // null = every user (admin only)
    public LocalDate from;
    public LocalDate to;
    public Integer categoryId;
    public ReportStatus status;
}