package lostfound.model;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

// all the numbers of one dashboard load
public class StatsSnapshot {
    private int lostReports;
    private int foundReports;
    private int openClaims;
    private int returnedItems;
    private double returnRate;   // 0.0 to 1.0
    private final Map<String, Integer> reportsByCategory = new LinkedHashMap<>();
    private final Map<LocalDate, Integer> reportsPerDay = new LinkedHashMap<>();
    private final Map<String, Integer> claimOutcomes = new LinkedHashMap<>();

    public int getLostReports() { return lostReports; }
    public void setLostReports(int v) { this.lostReports = v; }
    public int getFoundReports() { return foundReports; }
    public void setFoundReports(int v) { this.foundReports = v; }
    public int getOpenClaims() { return openClaims; }
    public void setOpenClaims(int v) { this.openClaims = v; }
    public int getReturnedItems() { return returnedItems; }
    public void setReturnedItems(int v) { this.returnedItems = v; }
    public double getReturnRate() { return returnRate; }
    public void setReturnRate(double v) { this.returnRate = v; }
    public Map<String, Integer> getReportsByCategory() { return reportsByCategory; }
    public Map<LocalDate, Integer> getReportsPerDay() { return reportsPerDay; }
    public Map<String, Integer> getClaimOutcomes() { return claimOutcomes; }
}