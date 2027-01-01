package phukienxemay.warranty;

import java.time.LocalDate;

import phukienxemay.catalog.Accessory;

public class WarrantyLookupResult {

	private final String productCode;
	private final String productName;
	private final int warrantyMonths;
	private final String orderId;
	private final LocalDate warrantyStartDate;
	private final LocalDate warrantyExpirationDate;

	private WarrantyLookupResult(String productCode, String productName, int warrantyMonths, String orderId,
			LocalDate warrantyStartDate, LocalDate warrantyExpirationDate) {

		this.productCode = productCode;
		this.productName = productName;
		this.warrantyMonths = warrantyMonths;
		this.orderId = orderId;
		this.warrantyStartDate = warrantyStartDate;
		this.warrantyExpirationDate = warrantyExpirationDate;
	}

	static WarrantyLookupResult from(WarrantyRecord record) {
		return new WarrantyLookupResult(record.getProductCode(), record.getProductName(), record.getWarrantyMonths(),
				record.getOrderId(), record.getWarrantyStartDate(), record.getWarrantyExpirationDate());
	}

	static WarrantyLookupResult withoutSale(Accessory accessory) {
		return new WarrantyLookupResult(accessory.getCode(), accessory.getName(), accessory.getWarrantyMonths(), null,
				null, null);
	}

	public String getProductCode() {
		return productCode;
	}

	public String getProductName() {
		return productName;
	}

	public int getWarrantyMonths() {
		return warrantyMonths;
	}

	public String getOrderId() {
		return orderId;
	}

	public LocalDate getWarrantyStartDate() {
		return warrantyStartDate;
	}

	public LocalDate getWarrantyExpirationDate() {
		return warrantyExpirationDate;
	}

	public boolean hasSaleData() {
		return orderId != null;
	}
}
