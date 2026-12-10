package com.morningleaf.mvc.controller.admin;

import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherType;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

/** V10: Admin manages vouchers - list / filter, create / edit, turn on / off, issue PERSONAL vouchers (BR29-BR31, BR33). */
@Controller
@RequestMapping("/admin/vouchers")
public class AdminVoucherController {

    private final VoucherService voucherService;

    public AdminVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) VoucherType type,
                       @RequestParam(required = false) String q, Model model) {
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        List<Voucher> vouchers = voucherService.findAll().stream()
                .filter(v -> type == null || v.getVoucherType() == type)
                .filter(v -> keyword.isEmpty()
                        || v.getCode().toLowerCase(Locale.ROOT).contains(keyword)
                        || v.getVoucherName().toLowerCase(Locale.ROOT).contains(keyword))
                .toList();
        model.addAttribute("vouchers", vouchers);
        model.addAttribute("types", VoucherType.values());
        model.addAttribute("selectedType", type);
        model.addAttribute("q", q);
        return "admin/vouchers";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes ra) {
        voucherService.toggleActive(id);
        Voucher v = voucherService.getById(id);
        ra.addFlashAttribute("success", "Voucher " + v.getCode() + (v.isActive() ? " is now active" : " has been turned off"));
        return "redirect:/admin/vouchers";
    }
}
