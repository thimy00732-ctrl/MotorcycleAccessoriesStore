package phukienxemay.sale;

import org.salespointframework.payment.PaymentMethod;

final class SimulatedBankTransfer extends PaymentMethod {

	private static final long serialVersionUID = 1L;

	static final SimulatedBankTransfer INSTANCE = new SimulatedBankTransfer();

	private SimulatedBankTransfer() {
		super("Chuyển khoản mô phỏng");
	}
}
