package lostfound.model;

import java.time.LocalDateTime;

public class Claim {
    private int id;
    private int foundReportId;
    private int claimantId;
    private Integer lostReportId;
    private String verificationQuestion;
    private String verificationAnswer;
    private String ownershipExplanation;
    private String identifyingDetails;
    private ClaimStatus status = ClaimStatus.PENDING;
    private Integer reviewerId;
    private String decisionReason;
    private LocalDateTime decisionDate;
    private boolean autoRejected;
    private LocalDateTime createdAt;

    // filled by joins, only for display
    private String foundReportTitle;
    private int finderId;
    private String claimantName;
    private String finderName;
    // only filled for the finder, never loaded in lists
    private String expectedAnswer;
    private ReportStatus reportStatus;   // status of the found report, filled by the join
    private String appealReason;   // the claimant's reason for escalating
    
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getFoundReportId() { return foundReportId; }
    public void setFoundReportId(int v) { this.foundReportId = v; }
    public int getClaimantId() { return claimantId; }
    public void setClaimantId(int v) { this.claimantId = v; }
    public Integer getLostReportId() { return lostReportId; }
    public void setLostReportId(Integer v) { this.lostReportId = v; }
    public String getVerificationQuestion() { return verificationQuestion; }
    public void setVerificationQuestion(String v) { this.verificationQuestion = v; }
    public String getVerificationAnswer() { return verificationAnswer; }
    public void setVerificationAnswer(String v) { this.verificationAnswer = v; }
    public String getOwnershipExplanation() { return ownershipExplanation; }
    public void setOwnershipExplanation(String v) { this.ownershipExplanation = v; }
    public String getIdentifyingDetails() { return identifyingDetails; }
    public void setIdentifyingDetails(String v) { this.identifyingDetails = v; }
    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus v) { this.status = v; }
    public Integer getReviewerId() { return reviewerId; }
    public void setReviewerId(Integer v) { this.reviewerId = v; }
    public String getDecisionReason() { return decisionReason; }
    public void setDecisionReason(String v) { this.decisionReason = v; }
    public LocalDateTime getDecisionDate() { return decisionDate; }
    public void setDecisionDate(LocalDateTime v) { this.decisionDate = v; }
    public boolean isAutoRejected() { return autoRejected; }
    public void setAutoRejected(boolean v) { this.autoRejected = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public String getFoundReportTitle() { return foundReportTitle; }
    public void setFoundReportTitle(String v) { this.foundReportTitle = v; }
    public int getFinderId() { return finderId; }
    public void setFinderId(int v) { this.finderId = v; }
    public String getClaimantName() { return claimantName; }
    public void setClaimantName(String v) { this.claimantName = v; }
    public String getFinderName() { return finderName; }
    public void setFinderName(String v) { this.finderName = v; }
    public String getExpectedAnswer() { return expectedAnswer; }
    public void setExpectedAnswer(String v) { this.expectedAnswer = v; }
    public ReportStatus getReportStatus() { return reportStatus; }
    public void setReportStatus(ReportStatus v) { this.reportStatus = v; }

    public String getAppealReason() { return appealReason; }
    public void setAppealReason(String v) { this.appealReason = v; }
    
    // the one rule for escalation: closed without a review, and the item is still reserved
    public boolean canEscalate() {
        return status == ClaimStatus.REJECTED && autoRejected && reportStatus == ReportStatus.CLAIMED;
    }
}