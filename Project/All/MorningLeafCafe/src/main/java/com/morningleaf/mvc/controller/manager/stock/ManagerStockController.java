package com.morningleaf.mvc.controller.manager.stock;

import com.morningleaf.mvc.dto.inventory.request.StockChangeDTO;
import com.morningleaf.mvc.dto.inventory.response.StockRowDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.inventory.StockMovementType;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.inventory.IngredientService;
import com.morningleaf.mvc.service.inventory.StockService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/manager/stock")
public class ManagerStockController {
    private final AccountService accountService;
    private final StockService stockService;
    private final IngredientService ingredientService;

    public ManagerStockController(AccountService accountService, StockService stockService, IngredientService ingredientService) {
        this.accountService = accountService;
        this.stockService = stockService;
        this.ingredientService = ingredientService;
    }

    @GetMapping
    public String list(Principal principal, Model model) {
        Branch branch = currentManager(principal).getBranch();
        if (branch == null) {
            model.addAttribute("noBranch", true);
            return "manager/stock/list";
        }

        List<StockRowDTO> rows = stockService.findStock(branch);
        List<StockRowDTO> lowRows = new ArrayList<>();
        for (StockRowDTO row : rows) {
            if (row.isLow()) {
                lowRows.add(row);
            }
        }

        List<LocalDate> futureDays = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 1; i <= 7; i++) {
            futureDays.add(today.plusDays(i));
        }

        model.addAttribute("branchName", branch.getBranchName());
        model.addAttribute("rows", rows);
        model.addAttribute("lowRows", lowRows);
        model.addAttribute("futureDays", futureDays);
        model.addAttribute("futureDemand", stockService.findFutureIngredientDemand(branch));
        model.addAttribute("history", stockService.findHistory(branch, null));
        return "manager/stock/list";
    }

    @GetMapping("/{ingredientId}")
    public String detail(@PathVariable Integer ingredientId, Principal principal, Model model) {
        Branch branch = currentManager(principal).getBranch();
        if (branch == null) {
            return "redirect:/manager/stock";
        }

        List<StockMovementType> types = new ArrayList<>();
        for (StockMovementType type : StockMovementType.values()) {
            if (type.isManual()) {
                types.add(type);
            }
        }

        StockChangeDTO form = new StockChangeDTO();
        form.setIngredientId(ingredientId);
        form.setMovementType(StockMovementType.IMPORT);

        model.addAttribute("branchName", branch.getBranchName());
        model.addAttribute("branchClosed", branch.getStatus() == BranchStatus.CLOSED);
        model.addAttribute("row", stockService.findStockRow(branch, ingredientId));
        model.addAttribute("units", ingredientService.getAllowedUnits(ingredientService.getById(ingredientId)));
        model.addAttribute("types", types);
        model.addAttribute("form", form);
        model.addAttribute("history", stockService.findHistory(branch, ingredientId));
        model.addAttribute("affectedDishes", stockService.findAffectedDishes(branch, ingredientId));
        return "manager/stock/detail";
    }

    @PostMapping("/change")
    public String change(@Valid @ModelAttribute("form") StockChangeDTO form, BindingResult result,
                         Principal principal, RedirectAttributes redirect) {
        if (form.getIngredientId() == null) {
            redirect.addFlashAttribute("error", "Vui lòng chọn nguyên liệu.");
            return "redirect:/manager/stock";
        }
        String back = "redirect:/manager/stock/" + form.getIngredientId();
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", result.getAllErrors().get(0).getDefaultMessage());
            return back;
        }

        stockService.recordChange(currentManager(principal), form);
        redirect.addFlashAttribute("success", form.getMovementType().getLabel() + " đã được lưu.");
        return back;
    }

    @PostMapping("/{ingredientId}/min")
    public String updateMin(@PathVariable Integer ingredientId, @RequestParam(required = false) BigDecimal minQuantity,
                            Principal principal, RedirectAttributes redirect) {
        stockService.updateMinQuantity(currentManager(principal), ingredientId, minQuantity);
        redirect.addFlashAttribute("success", "Đã cập nhật mức tối thiểu.");
        return "redirect:/manager/stock/" + ingredientId;
    }

    private Account currentManager(Principal principal) {
        return accountService.getByUsername(principal.getName());
    }
}
