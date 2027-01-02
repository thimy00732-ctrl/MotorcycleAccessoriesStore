package phukienxemay.sale;

import org.salespointframework.payment.Cash;
import org.salespointframework.payment.PaymentMethod;

public enum PaymentMethodType {
	CASH("Tiền mặt", Cash.CASH),
	BANK_TRANSFER("Chuyển khoản", SimulatedBankTransfer.INSTANCE);

	private final String displayName;
	private final PaymentMethod salespointPaymentMethod;

	PaymentMethodType(String displayName, PaymentMethod salespointPaymentMethod) {
		this.displayName = displayName;
		this.salespointPaymentMethod = salespointPaymentMethod;
	}

	public String getDisplayName() {
		return displayName;
	}

	public PaymentMethod getSalespointPaymentMethod() {
		return salespointPaymentMethod;
	}
}
