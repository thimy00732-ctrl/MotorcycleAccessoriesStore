package phukienxemay.sale;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import javax.money.Monetary;
import javax.money.MonetaryAmount;

import org.javamoney.moneta.Money;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderCompletionFailure;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.payment.Cash;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.data.util.Streamable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import phukienxemay.catalog.Accessory;
import phukienxemay.catalog.AccessoryCatalog;

@Service
@Transactional
public class SaleService {

	private static final String CURRENCY = "VND";

	private final Cart cart;
	private final AccessoryCatalog accessories;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final OrderManagement<Order> orders;
	private final UserAccountManagement userAccounts;
	private final SaleOrderRepository saleOrders;
	private final BusinessTime businessTime;

	SaleService(Cart cart, AccessoryCatalog accessories,
			UniqueInventory<UniqueInventoryItem> inventory, OrderManagement<Order> orders,
			UserAccountManagement userAccounts, SaleOrderRepository saleOrders, BusinessTime businessTime) {
		this.cart = cart;
		this.accessories = accessories;
		this.inventory = inventory;
		this.orders = orders;
		this.userAccounts = userAccounts;
		this.saleOrders = saleOrders;
		this.businessTime = businessTime;
	}

	public Streamable<Accessory> findActiveAccessories() {
		return accessories.findAll().filter(Accessory::isActive);
	}

	public Cart getCart() {
		return cart;
	}

	public Streamable<CartItem> findCartItems() {
		return Streamable.of((Iterable<CartItem>) cart);
	}

	public MonetaryAmount getTotal() {
		return cart.stream()
				.map(CartItem::getPrice)
				.reduce(MonetaryAmount::add)
				.orElse(Money.of(0, Monetary.getCurrency(CURRENCY)));
	}

	public List<SaleOrder> findOrdersVisibleTo(String username, boolean manager, LocalDate fromDate, LocalDate toDate) {
		var visibleOrders = manager ? saleOrders.findAllByOrderBySoldAtDesc()
				: saleOrders.findAllBySoldByOrderBySoldAtDesc(username);
		return visibleOrders.stream()
				.filter(order -> fromDate == null || !order.getSoldAt().toLocalDate().isBefore(fromDate))
				.filter(order -> toDate == null || !order.getSoldAt().toLocalDate().isAfter(toDate))
				.toList();
	}

	public void validateDateRange(LocalDate fromDate, LocalDate toDate) {
		if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
			throw new SaleCartException("Ngày bắt đầu không được sau ngày kết thúc.");
		}
	}

	public SaleOrder findOrderVisibleTo(Long orderId, String username, boolean manager) {
		return (manager ? saleOrders.findById(orderId)
				: saleOrders.findByIdAndSoldBy(orderId, username))
				.orElseThrow(() -> new SaleCartException("Không tìm thấy đơn hàng."));
	}

	public void add(String accessoryCode, int quantity) {
		validateQuantity(quantity);

		var accessory = accessories.findByCodeIgnoreCase(accessoryCode.trim())
				.orElseThrow(() -> new SaleCartException("Không tìm thấy phụ kiện mã " + accessoryCode + "."));
		validateActive(accessory);

		var combinedQuantity = cart.getQuantity(accessory).add(Quantity.of(quantity));
		validateStock(accessory, combinedQuantity);
		cart.addOrUpdateItem(accessory, Quantity.of(quantity));
	}

	public void update(String itemId, int quantity) {
		validateQuantity(quantity);

		var item = cart.getItem(itemId)
				.orElseThrow(() -> new SaleCartException("Không tìm thấy dòng phụ kiện trong giỏ."));
		var accessory = (Accessory) item.getProduct();
		validateActive(accessory);
		validateStock(accessory, Quantity.of(quantity));

		cart.removeItem(itemId);
		cart.addOrUpdateItem(accessory, Quantity.of(quantity));
	}

	public void remove(String itemId) {
		if (cart.getItem(itemId).isEmpty()) {
			throw new SaleCartException("Không tìm thấy dòng phụ kiện trong giỏ.");
		}
		cart.removeItem(itemId);
	}

	private void validateQuantity(int quantity) {
		if (quantity <= 0) {
			throw new SaleCartException("Số lượng phải lớn hơn 0.");
		}
	}

	private void validateActive(Accessory accessory) {
		if (!accessory.isActive()) {
			throw new SaleCartException("Phụ kiện " + accessory.getCode() + " đã ngừng bán.");
		}
	}

	private void validateStock(Accessory accessory, Quantity quantity) {
		var stock = inventory.findByProduct(accessory)
				.orElseThrow(() -> new SaleCartException("Phụ kiện " + accessory.getCode() + " chưa có dữ liệu tồn kho."));

		if (!stock.hasSufficientQuantity(quantity)) {
			throw new SaleCartException("Số lượng phụ kiện " + accessory.getCode()
					+ " vượt quá tồn kho hiện có (" + stock.getQuantity().getAmount().stripTrailingZeros().toPlainString() + ").");
		}
	}

	@Transactional
	public SaleOrder checkout(String username, PaymentMethodType paymentMethod) {
		if (cart.isEmpty()) {
			throw new SaleCartException("Giỏ hàng đang trống, không thể thanh toán.");
		}
		if (paymentMethod == null) {
			throw new SaleCartException("Vui lòng xác nhận hình thức thanh toán.");
		}

		var soldAt = businessTime.getTime();
		for (CartItem item : cart) {
			var accessory = accessories.findById(item.getProduct().getId())
					.orElseThrow(() -> new SaleCartException("Không tìm thấy phụ kiện " + item.getProductName() + "."));
			validateActive(accessory);
			validateStock(accessory, item.getQuantity());
		}

		var account = userAccounts.findByUsername(username)
				.orElseThrow(() -> new SaleCartException("Không tìm thấy tài khoản nhân viên đang đăng nhập."));

		var order = cart.createOrderFor(account.getId());
		order.setPaymentMethod(Cash.CASH);
		order.addChargeLine(Money.of(0, Monetary.getCurrency(CURRENCY)), "Điều chỉnh tiền tệ VND");
		order = orders.save(order);

		if (!orders.payOrder(order)) {
			throw new SaleCartException("Không thể xác nhận thanh toán của đơn hàng.");
		}

		var total = order.getTotal().getNumber().numberValueExact(java.math.BigDecimal.class)
				.setScale(2, RoundingMode.HALF_UP);
		var saleOrder = new SaleOrder(order.getId().toString(), username, soldAt, total, paymentMethod);
		var warrantyStartDate = soldAt.toLocalDate();

		for (CartItem item : cart) {
			var accessory = accessories.findById(item.getProduct().getId())
					.orElseThrow(() -> new SaleCartException("Không tìm thấy phụ kiện " + item.getProductName() + "."));
			var quantity = item.getQuantity().getAmount().intValueExact();
			var unitPrice = accessory.getPrice().getNumber().numberValueExact(java.math.BigDecimal.class)
					.setScale(2, RoundingMode.HALF_UP);
			saleOrder.addLine(new SaleOrderLine(saleOrder, accessory.getId().toString(), accessory.getCode(),
					accessory.getName(), unitPrice, quantity, accessory.getWarrantyMonths(), warrantyStartDate));
		}

		var savedSaleOrder = saleOrders.save(saleOrder);

		try {
			orders.completeOrder(order);
		} catch (OrderCompletionFailure ex) {
			throw new SaleCartException("Hoàn tất đơn hàng thất bại: " + ex.getMessage());
		} catch (RuntimeException ex) {
			throw new SaleCartException("Hoàn tất đơn hàng thất bại: " + ex.getMessage());
		}

		cart.clear();
		return savedSaleOrder;
	}
}