package lostfound.json;

// the JSON shape of one claim summary; the private answer, explanation and identifying details are never exported
public class ClaimSummaryDto {
    public Integer claimId;
    public Integer foundReportId;
    public String claimStatus;// PENDING, APPROVED, ...
    public String reportTitle;//the found item's title, for readability
    public String claimantName;
    public String finderName;
    public String decisionReason;
    public String decisionDate;//ISO timestamp or null
    public String createdAt;//ISO timestamp
}