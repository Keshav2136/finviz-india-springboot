package com.keshav.finvizindia.web;

import com.keshav.finvizindia.service.ScreenerService;
import com.keshav.finvizindia.service.ScreenerService.Direction;
import com.keshav.finvizindia.service.ScreenerService.ScreenFilters;
import com.keshav.finvizindia.service.ScreenerService.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
public class WebController {

    private final ScreenerService service;

    public WebController(ScreenerService service) { this.service = service; }

    @GetMapping("/")
    public String screener(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sector,
            @RequestParam(required = false) String exchange,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minChange,
            @RequestParam(required = false) BigDecimal maxChange,
            @RequestParam(required = false) Long minVolume,
            @RequestParam(required = false, defaultValue = "ALL") Direction direction,
            @RequestParam(required = false, defaultValue = "CHANGE_PERCENT") Sort sort,
            @RequestParam(required = false, defaultValue = "false") boolean ascending,
            Model model) {
        ScreenFilters filters = new ScreenFilters(q, sector, exchange, minPrice, maxPrice,
                minChange, maxChange, minVolume, direction, sort, ascending);
        model.addAttribute("filters", filters);
        model.addAttribute("sectors", service.sectors());
        try {
            model.addAttribute("rows", service.screen(filters));
        } catch (IllegalArgumentException e) {
            model.addAttribute("rows", java.util.List.of());
            model.addAttribute("error", e.getMessage());
        }
        return "screener";
    }

    @GetMapping("/heatmap")
    public String heatmap(Model model) {
        model.addAttribute("rows", service.heatmap());
        return "heatmap";
    }

    @GetMapping("/stock/{symbol}")
    public String detail(@PathVariable String symbol, Model model) {
        var row = service.find(symbol)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown symbol"));
        model.addAttribute("row", row);
        model.addAttribute("history", service.history(row.symbol()));
        return "detail";
    }

    @PostMapping("/refresh")
    public String refresh(RedirectAttributes redirect) {
        var result = service.refreshAll();
        redirect.addFlashAttribute("notice",
                "Yahoo delayed refresh: " + result.updated() + "/" + result.attempted()
                        + " updated, " + result.failed() + " failed (previous data kept).");
        return "redirect:/";
    }
}
