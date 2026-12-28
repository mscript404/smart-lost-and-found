package lostfound.json;

import java.util.List;

// the top-level object written to every JSON export
public class ExportFile {
    public static final int VERSION = 1;
    public static final String APP = "smart-lost-and-found";

    public String app = APP;
    public int version = VERSION;
    public String exportedAt;
    public List<ReportDto> reports;
    public List<ClaimSummaryDto> claims;
}