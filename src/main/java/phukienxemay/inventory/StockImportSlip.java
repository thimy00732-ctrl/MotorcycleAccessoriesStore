package phukienxemay.inventory;

import java.time.LocalDateTime;
import java.util.List;

public class StockImportSlip {

	private final String importCode;
	private final LocalDateTime importedAt;
	private final String importedBy;
	private final List<StockImport> lines;

	StockImportSlip(String importCode, LocalDateTime importedAt, String importedBy, List<StockImport> lines) {
		this.importCode = importCode;
		this.importedAt = importedAt;
		this.importedBy = importedBy;
		this.lines = List.copyOf(lines);
	}

	public String getImportCode() { return importCode; }
	public LocalDateTime getImportedAt() { return importedAt; }
	public String getImportedBy() { return importedBy; }
	public List<StockImport> getLines() { return lines; }
}
