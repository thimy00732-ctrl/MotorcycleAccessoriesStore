package phukienxemay.statistics;

import java.math.BigDecimal;

public record RevenueEntry(String period, BigDecimal revenue) {

	public String getRevenueDisplay() {
		return revenue.stripTrailingZeros().toPlainString();
	}
}
