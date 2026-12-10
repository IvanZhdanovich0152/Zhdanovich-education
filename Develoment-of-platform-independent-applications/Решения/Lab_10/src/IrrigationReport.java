import java.util.List;

public record IrrigationReport(List<ReportEntry> entries, String statsSummary) {
}