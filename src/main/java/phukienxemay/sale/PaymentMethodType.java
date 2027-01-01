package phukienxemay.sale;

public enum PaymentMethodType {
	CASH("Tiền mặt"),
	BANK_TRANSFER("Chuyển khoản");

	private final String displayName;

	PaymentMethodType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
