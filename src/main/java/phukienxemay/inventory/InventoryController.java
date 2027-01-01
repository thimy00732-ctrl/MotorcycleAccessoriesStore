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
				inventory.importStock(form.getAccessoryCode(), form.getQuantity(), principal.getName());
				return "redirect:/stock";
			} catch (UnknownAccessoryCodeException ex) {
				errors.rejectValue("accessoryCode", "stock.accessory.invalid", ex.getMessage());
			}
		}

		return showStock(form, model);
	}

	private String showStock(StockImportForm form, Model model) {

		model.addAttribute("stock", inventory.findStock());
		model.addAttribute("imports", inventory.findImports());
		model.addAttribute("accessories", inventory.findAccessories());
		model.addAttribute("stockImportForm", form);
		return "stock";
	}
}
