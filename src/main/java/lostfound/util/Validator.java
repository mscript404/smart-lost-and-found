package lostfound.util;

import java.time.LocalDate;
import lostfound.exception.ValidationException;
import lostfound.model.FoundReport;
import lostfound.model.Report;

// Single source of truth for report validation.
// Called by ReportService.create, ReportService.update, and JsonService.importReports.
public class Validator {

    public static void validateReport(Report r) {
        // Required fields on every report.
        if (r.getTitle() == null || r.getTitle().isBlank()) {
            throw new ValidationException("Title is required.");
        }
        if (r.getCategory() == null) {
            throw new ValidationException("Choose a category.");
        }
        if (r.getEventDate() == null) {
            throw new ValidationException("Choose a date.");
        }
        // An event cannot happen in the future.
        if (r.getEventDate().isAfter(LocalDate.now())) {
            throw new ValidationException("The date cannot be in the future.");
        }

        // Length caps matching the database columns, so we fail before INSERT fails.
        limit(r.getTitle(), 120, "Title");
        limit(r.getColor(), 40, "Color");
        limit(r.getBrand(), 60, "Brand");
        limit(r.getLocationDescription(), 255, "Location");

        // Found reports have extra rules: location is required, and they must carry
        // a private verification question + answer so the owner can prove ownership.
        if (r instanceof FoundReport) {
            FoundReport f = (FoundReport) r;
            if (r.getLocationDescription() == null || r.getLocationDescription().isBlank()) {
                throw new ValidationException("Say where the item was found.");
            }
            if (f.getVerificationQuestion() == null || f.getVerificationAnswer() == null) {
                throw new ValidationException("A found item needs a private verification question and answer.");
            }
            limit(f.getVerificationQuestion(), 255, "Question");
            limit(f.getVerificationAnswer(), 255, "Answer");
            // Only the question is scanned: the answer is private and never shown publicly,
            // so it's allowed to contain a serial number.
            noLongNumbers(f.getVerificationQuestion());
        }

        // Public fields must not leak ID / passport / card numbers.
        noLongNumbers(r.getTitle());
        noLongNumbers(r.getDescription());
        noLongNumbers(r.getDistinguishingFeatures());
        noLongNumbers(r.getLocationDescription());
    }

    // Enforces the database column limit before the INSERT can fail.
    private static void limit(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
    }

    // Refuses any field containing a 9+ digit run after stripping spaces/hyphens,
    // which catches 16-digit card numbers typed as "1234 5678 9012 3456".
    private static void noLongNumbers(String text) {
        if (text != null && text.replaceAll("[\\s-]", "").matches(".*\\d{9,}.*")) {
            throw new ValidationException("Do not include full ID, passport or card numbers in a public field.");
        }
    }
}