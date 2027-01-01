package phukienxemay.sale;

public enum SaleOrderStatus {
	COMPLETED("Đã hoàn tất");

	private final String displayName;

	SaleOrderStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
