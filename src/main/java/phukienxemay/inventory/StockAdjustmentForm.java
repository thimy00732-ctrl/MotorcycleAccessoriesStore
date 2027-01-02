package phukienxemay.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class StockAdjustmentForm {

	@NotNull(message = "{stock.adjustment.required}")
	@Min(value = 0, message = "{stock.adjustment.nonNegative}")
	private Integer quantity;

	public StockAdjustmentForm() {}

	public StockAdjustmentForm(Integer quantity) {
		this.quantity = quantity;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}
}
