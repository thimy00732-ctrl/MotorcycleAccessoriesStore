package phukienxemay.statistics;

import java.math.BigDecimal;

public class BestSellingProduct {

	private final String productCode;
	private final String productName;
	private final BigDecimal quantitySold;
	private final int rank;

	BestSellingProduct(String productCode, String productName, BigDecimal quantitySold, int rank) {
		this.productCode = productCode;
		this.productName = productName;
		this.quantitySold = quantitySold;
		this.rank = rank;
	}

	public String getProductCode() {
		return productCode;
	}

	public String getProductName() {
		return productName;
	}

	public BigDecimal getQuantitySold() {
		return quantitySold;
	}

	public String getQuantitySoldDisplay() {
		return quantitySold.stripTrailingZeros().toPlainString();
	}

	public int getRank() {
		return rank;
	}
}
