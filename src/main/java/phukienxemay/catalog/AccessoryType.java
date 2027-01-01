package phukienxemay.catalog;

public enum AccessoryType {
	HELMET("Mũ bảo hiểm"),
	GLOVES("Găng tay"),
	LOCK("Khóa xe"),
	LIGHTING("Đèn và điện"),
	PROTECTION("Đồ bảo hộ"),
	DECORATION("Trang trí"),
	OTHER("Khác");

	private final String displayName;

	AccessoryType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
