package lostfound.model;

import java.util.LinkedHashMap;
import java.util.Map;

// A plain data holder for ONE candidate match between a lost report and a found report.
// It carries: which found report matched, the final score, the per-criterion breakdown,
// and the JSON form of that breakdown (so it can be stored in the database).
public class MatchResult {

    // The found report this result is about (the candidate item).
    // Declared as the abstract Report type, but always a FoundReport in practice.
    private Report found;

    // Final weighted score, 0.0 .. 1.0. Computed by MatchingService.score(...).
    private double score;

    // One entry per criterion that contributed: e.g. "Category" -> 1.0, "Date" -> 0.9.
    // LinkedHashMap keeps insertion order so the UI always renders the bars in the same order.
    private Map<String, Double> breakdown = new LinkedHashMap<>();

    // The same breakdown serialized to JSON (Gson), used only for persistence in match_results.
    private String breakdownJson;

    // Getter for the candidate found report.
    public Report getFound() { return found; }

    // Setter for the candidate found report (called once when the MatchResult is built).
    public void setFound(Report found) { this.found = found; }

    // Getter for the final weighted score (0.0 .. 1.0).
    public double getScore() { return score; }

    // Setter for the final weighted score (called by MatchingService.score).
    public void setScore(double score) { this.score = score; }

    // Getter for the per-criterion breakdown map (used by the UI to draw the bars).
    public Map<String, Double> getBreakdown() { return breakdown; }

    // Setter for the breakdown map (replaces it entirely; used while scoring).
    public void setBreakdown(Map<String, Double> breakdown) { this.breakdown = breakdown; }

    // Getter for the JSON form of the breakdown (used by the DAO when saving).
    public String getBreakdownJson() { return breakdownJson; }

    // Setter for the JSON form of the breakdown (set right after the map is built).
    public void setBreakdownJson(String breakdownJson) { this.breakdownJson = breakdownJson; }

    // Convenience for the UI: the score as a whole percentage (e.g. 0.72 -> 72).
    // Avoids repeating Math.round(score * 100) everywhere in the view.
    public int getPercent() { return (int) Math.round(score * 100); }
}