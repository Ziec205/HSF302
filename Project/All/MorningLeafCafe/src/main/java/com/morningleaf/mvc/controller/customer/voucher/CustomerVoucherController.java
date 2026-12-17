package com.morningleaf.mvc.controller.customer.voucher;

import com.morningleaf.mvc.dto.voucher.response.WalletVoucherDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/vouchers")
public class CustomerVoucherController {
    private final VoucherService voucherService;

    public CustomerVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public String wallet(@RequestParam(required = false) String tab,
                         @ModelAttribute("currentUser") Account customer, Model model) {
        List<WalletVoucherDTO> available = new ArrayList<>();
        List<WalletVoucherDTO> used = new ArrayList<>();
        List<WalletVoucherDTO> expired = new ArrayList<>();
        for (WalletVoucherDTO voucher : voucherService.findWalletHistory(customer)) {
            if (WalletVoucherDTO.USED.equals(voucher.getState())) {
                used.add(voucher);
            } else if (WalletVoucherDTO.EXPIRED.equals(voucher.getState())) {
                expired.add(voucher);
            } else {
                available.add(voucher);
            }
        }

        String selectedTab = "available";
        List<WalletVoucherDTO> vouchers = available;
        if ("used".equals(tab)) {
            selectedTab = "used";
            vouchers = used;
        } else if ("expired".equals(tab)) {
            selectedTab = "expired";
            vouchers = expired;
        }

        model.addAttribute("tab", selectedTab);
        model.addAttribute("vouchers", vouchers);
        model.addAttribute("availableCount", available.size());
        model.addAttribute("usedCount", used.size());
        model.addAttribute("expiredCount", expired.size());
        return "customer/voucher/list";
    }
}
