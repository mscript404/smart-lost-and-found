package lostfound.model;

public class LostReport extends Report {
    @Override
    public String getType() { return LOST; }

    @Override
    public String getDateLabel() { return "Lost on"; }
}