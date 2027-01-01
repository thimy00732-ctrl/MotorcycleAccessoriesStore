package phukienxemay.statistics;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@PreAuthorize("hasRole('MANAGER')")
class BestSellingProductController {

	private final BestSellingProductService statistics;

	BestSellingProductController(BestSellingProductService statistics) {
		this.statistics = statistics;
	}

	@GetMapping("/statistics/best-selling")
	String bestSelling(Model model) {
		model.addAttribute("products", statistics.findBestSelling());
		return "statistics/best-selling";
	}
}
