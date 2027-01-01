package phukienxemay.statistics;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public enum RevenuePeriod {
	DAY("Theo ngày"),
	MONTH("Theo tháng");

	private static final DateTimeFormatter DAY_KEY = DateTimeFormatter.ISO_LOCAL_DATE;
	private static final DateTimeFormatter MONTH_KEY = DateTimeFormatter.ofPattern("yyyy-MM");

	private final String displayName;

	RevenuePeriod(String displayName) {
		this.displayName = displayName;
	}

	public String key(LocalDateTime soldAt) {
		return this == DAY ? soldAt.toLocalDate().format(DAY_KEY) : soldAt.format(MONTH_KEY);
	}

	public String display(String key) {
		if (this == DAY) {
			return LocalDateTime.parse(key + "T00:00:00").format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
		}
		return LocalDateTime.parse(key + "-01T00:00:00").format(DateTimeFormatter.ofPattern("MM/yyyy"));
	}

	public String getDisplayName() {
		return displayName;
	}
}
