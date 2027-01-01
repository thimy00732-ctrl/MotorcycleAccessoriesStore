package phukienxemay.sale;

import java.time.LocalDate;
import java.security.Principal;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@PreAuthorize("hasAnyRole('MANAGER', 'SALES_STAFF')")
class SaleController {

	private final SaleService sales;

	SaleController(SaleService sales) {
		this.sales = sales;
	}

	@GetMapping("/cart")
	String cart(Model model) {
		return showCart(model, null);
	}

	@PostMapping("/cart/items")
	String add(@RequestParam String accessoryCode,
			@RequestParam int quantity, Model model) {
		try {
			sales.add(accessoryCode, quantity);
			return "redirect:/cart";
		} catch (SaleCartException ex) {
			return showCart(model, ex.getMessage());
		}
	}

	@PostMapping("/cart/items/{itemId}")
	String update(@PathVariable String itemId,
			@RequestParam int quantity, Model model) {
		try {
			sales.update(itemId, quantity);
			return "redirect:/cart";
		} catch (SaleCartException ex) {
			return showCart(model, ex.getMessage());
		}
	}

	@PostMapping("/cart/items/{itemId}/remove")
	String remove(@PathVariable String itemId, Model model) {
		try {
			sales.remove(itemId);
			return "redirect:/cart";
		} catch (SaleCartException ex) {
			return showCart(model, ex.getMessage());
		}
	}

	@PostMapping("/cart/checkout")
	String checkout(Principal principal, @RequestParam(required = false) String paymentMethod, Model model) {
		try {
			PaymentMethodType method;
			try {
				method = paymentMethod == null ? null : PaymentMethodType.valueOf(paymentMethod);
			} catch (IllegalArgumentException ex) {
				throw new SaleCartException("Hình thức thanh toán không hợp lệ.");
			}
			var saleOrder = sales.checkout(principal.getName(), method);
			return showCart(model, null, "Xác nhận thanh toán " + saleOrder.getPaymentMethod().getDisplayName()
					+ " thành công. Mã đơn: " + saleOrder.getId());
		} catch (SaleCartException ex) {
			return showCart(model, ex.getMessage(), null);
		}
	}

	@GetMapping("/sales/orders")
	String orders(Principal principal, Authentication authentication,
			@RequestParam(required = false) LocalDate fromDate,
			@RequestParam(required = false) LocalDate toDate, Model model) {
		boolean manager = hasManagerRole(authentication);
		String error = null;
		try {
			sales.validateDateRange(fromDate, toDate);
		} catch (SaleCartException ex) {
			error = ex.getMessage();
		}
		model.addAttribute("orders", error == null
				? sales.findOrdersVisibleTo(principal.getName(), manager, fromDate, toDate)
				: java.util.List.of());
		model.addAttribute("managerView", manager);
		model.addAttribute("fromDate", fromDate);
		model.addAttribute("toDate", toDate);
		model.addAttribute("orderFilterError", error);
		return "sales/orders";
	}

	@GetMapping("/sales/orders/{id}")
	String orderDetail(@PathVariable Long id, Principal principal, Authentication authentication, Model model) {
		try {
			var saleOrder = sales.findOrderVisibleTo(id, principal.getName(), hasManagerRole(authentication));
			model.addAttribute("saleOrder", saleOrder);
			return "sales/order-detail";
		} catch (SaleCartException ex) {
			throw new org.springframework.web.server.ResponseStatusException(
					org.springframework.http.HttpStatus.NOT_FOUND, ex.getMessage());
		}
	}

	private boolean hasManagerRole(Authentication authentication) {
		return authentication.getAuthorities().stream()
				.anyMatch(authority -> authority.getAuthority().equals("ROLE_MANAGER"));
	}

	private String showCart(Model model, String error) {
		return showCart(model, error, null);
	}

	private String showCart(Model model, String error, String success) {
		model.addAttribute("accessories", sales.findActiveAccessories());
		model.addAttribute("cartItems", sales.findCartItems());
		model.addAttribute("cartTotal", sales.getTotal());
		model.addAttribute("cartError", error);
		model.addAttribute("cartSuccess", success);
		model.addAttribute("paymentMethods", PaymentMethodType.values());
		return "cart";
	}
}