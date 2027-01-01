package phukienxemay.inventory;

import java.security.Principal;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import jakarta.servlet.http.HttpServletResponse;

@Controller
@PreAuthorize("hasAnyRole('MANAGER', 'SALES_STAFF')")
class InventoryController {

	private final InventoryService inventory;

	InventoryController(InventoryService inventory) {
		this.inventory = inventory;
	}

	@GetMapping("/stock")
	String stock(Model model) {
		return showStock(new StockImportForm(), model);
	}

	@PostMapping("/stock/import")
	@PreAuthorize("hasRole('MANAGER')")
	String importStock(@Valid @ModelAttribute("stockImportForm") StockImportForm form, BindingResult errors,
			Principal principal, Model model) {

		if (!errors.hasErrors()) {
			try {
				var items = form.getLines().stream()
						.map(line -> new StockImportItem(line.getAccessoryCode(), line.getQuantity())).toList();
				inventory.importStock(items, principal.getName());
				return "redirect:/stock";
			} catch (UnknownAccessoryCodeException ex) {
				for (int index = 0; index < form.getLines().size(); index++) {
					if (ex.getMessage().contains(String.valueOf(form.getLines().get(index).getAccessoryCode()))) {
						errors.rejectValue("lines[" + index + "].accessoryCode", "stock.accessory.invalid", ex.getMessage());
					}
				}
			}
		}

		return showStock(form, model);
	}

	@GetMapping("/stock/imports")
	@PreAuthorize("hasRole('MANAGER')")
	String importHistory(Model model) {
		model.addAttribute("slips", inventory.findImportSlips());
		return "stock-import-history";
	}

	@GetMapping("/stock/imports/{code}")
	@PreAuthorize("hasRole('MANAGER')")
	String importDetails(@PathVariable String code, Model model, HttpServletResponse response) {
		try {
			model.addAttribute("slip", inventory.findImportSlip(code));
		} catch (UnknownStockImportCodeException ex) {
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			model.addAttribute("importError", ex.getMessage());
		}
		return "stock-import-detail";
	}

	private String showStock(StockImportForm form, Model model) {
		if (form.getLines().isEmpty() || form.getLines().stream().anyMatch(java.util.Objects::isNull)) {
			form.setLines(form.getLines().isEmpty() ? java.util.List.of(new StockImportLineForm())
					: form.getLines().stream().map(line -> line == null ? new StockImportLineForm() : line).toList());
		}

		model.addAttribute("stock", inventory.findStock());
		model.addAttribute("imports", java.util.List.of());
		model.addAttribute("accessories", inventory.findAccessories());
		model.addAttribute("stockImportForm", form);
		return "stock";
	}
}
