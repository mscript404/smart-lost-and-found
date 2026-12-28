package lostfound.model;

public class FoundReport extends Report {
    private String verificationQuestion;
    private String verificationAnswer; //this should be hashed and used silently when comparing and running algorithm to match

    @Override
    public String getType() { return FOUND; }

    @Override
    public String getDateLabel() { return "Found on"; }

    public String getVerificationQuestion() { return verificationQuestion; }
    public void setVerificationQuestion(String q) { this.verificationQuestion = q; }
    public String getVerificationAnswer() { return verificationAnswer; }
    public void setVerificationAnswer(String a) { this.verificationAnswer = a; }
}