package phukienxemay.inventory;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public class StockImportForm {

	@NotEmpty
	private List<@NotNull @jakarta.validation.Valid StockImportLineForm> lines = new ArrayList<>();

	public List<StockImportLineForm> getLines() {
		return lines;
	}

	public void setLines(List<StockImportLineForm> lines) {
		this.lines = lines == null ? new ArrayList<>() : lines;
	}
}
