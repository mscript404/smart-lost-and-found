package lostfound.service;

import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import lostfound.exception.AppException;
import lostfound.model.StatsSnapshot;

public class PdfExportService {

    public Path exportPdf(StatsSnapshot s) {
        try {
            Path dir = Paths.get("exports");
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            Path file = dir.resolve("statistics-" + stamp + ".pdf");

            Document document = new Document();
            PdfWriter.getInstance(document, new FileOutputStream(file.toFile()));
            document.open();

            // --- Title ---
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Paragraph title = new Paragraph("Smart Lost and Found - Statistics Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Paragraph date = new Paragraph("Generated on: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), subFont);
            date.setAlignment(Element.ALIGN_CENTER);
            date.setSpacingAfter(20f);
            document.add(date);

            // --- Totals Section ---
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
            document.add(new Paragraph("Overview", sectionFont));
            
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 12);
            document.add(new Paragraph("Lost reports: " + s.getLostReports(), normalFont));
            document.add(new Paragraph("Found reports: " + s.getFoundReports(), normalFont));
            document.add(new Paragraph("Open claims: " + s.getOpenClaims(), normalFont));
            document.add(new Paragraph("Returned items: " + s.getReturnedItems(), normalFont));
            document.add(new Paragraph("Return rate: " + Math.round(s.getReturnRate() * 100) + "%", normalFont));
            document.add(new Paragraph("\n"));

            // --- Reports by Category ---
            document.add(new Paragraph("Reports by Category", sectionFont));
            for (Map.Entry<String, Integer> e : s.getReportsByCategory().entrySet()) {
                document.add(new Paragraph("  - " + e.getKey() + ": " + e.getValue(), normalFont));
            }
            document.add(new Paragraph("\n"));

            // --- Claim Outcomes ---
            document.add(new Paragraph("Claim Outcomes", sectionFont));
            for (Map.Entry<String, Integer> e : s.getClaimOutcomes().entrySet()) {
                document.add(new Paragraph("  - " + e.getKey() + ": " + e.getValue(), normalFont));
            }
            document.add(new Paragraph("\n"));

            // --- Reports Over Time ---
            document.add(new Paragraph("Reports Created Over Time", sectionFont));
            for (Map.Entry<LocalDate, Integer> e : s.getReportsPerDay().entrySet()) {
                document.add(new Paragraph("  - " + e.getKey() + ": " + e.getValue(), normalFont));
            }

            document.close();
            return file;

        } catch (DocumentException | IOException e) {
            e.printStackTrace();
            throw new AppException("Could not write the PDF file.");
        }
    }
}