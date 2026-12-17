package com.morningleaf.mvc.controller.admin.voucher;

import com.morningleaf.mvc.dto.voucher.request.VoucherCampaignDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.voucher.CampaignAudienceType;
import com.morningleaf.mvc.entity.voucher.CampaignTriggerType;
import com.morningleaf.mvc.exception    .BusinessException;
import com.morningleaf.mvc.service.voucher.VoucherCampaignService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** F16: Admin management of automated voucher campaigns (Birthday, Holiday, Promo Range). */
@Controller
@RequestMapping("/admin/voucher-campaigns")
public class AdminVoucherCampaignController {

    private final VoucherCampaignService campaignService;

    public AdminVoucherCampaignController(VoucherCampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @GetMapping
    public String page(Model model) {
        if (!model.containsAttribute("campaignForm")) {
            model.addAttribute("campaignForm", new VoucherCampaignDTO());
        }
        populateModel(model);
        return "admin/voucher/voucher-campaigns";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, Model model) {
        model.addAttribute("campaignForm", campaignService.getDtoById(id));
        populateModel(model);
        return "admin/voucher/voucher-campaigns";
    }

    @PostMapping
    public String save(
            @Valid @ModelAttribute("campaignForm") VoucherCampaignDTO campaignForm,
            BindingResult bindingResult,
            @ModelAttribute("currentUser") Account admin,
            Model model,
            RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            populateModel(model);
            return "admin/voucher/voucher-campaigns";
        }
        try {
            boolean isEdit = campaignForm.getCampaignId() != null;
            campaignService.save(admin, campaignForm);
            ra.addFlashAttribute("success", isEdit ? "Đã cập nhật chiến dịch voucher." : "Đã tạo chiến dịch voucher.");
            return "redirect:/admin/voucher-campaigns";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            populateModel(model);
            return "admin/voucher/voucher-campaigns";
        }
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes ra) {
        campaignService.toggleActive(id);
        ra.addFlashAttribute("success", "Đã cập nhật trạng thái chiến dịch.");
        return "redirect:/admin/voucher-campaigns";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, RedirectAttributes ra) {
        campaignService.delete(id);
        ra.addFlashAttribute("success", "Đã xóa chiến dịch voucher.");
        return "redirect:/admin/voucher-campaigns";
    }

    @PostMapping("/run-now")
    public String runNow(RedirectAttributes ra) {
        int issued = campaignService.runDailyCampaigns(LocalDate.now());
        ra.addFlashAttribute("success", "Đã chạy chiến dịch của hôm nay: phát " + issued + " voucher.");
        return "redirect:/admin/voucher-campaigns";
    }

    private void populateModel(Model model) {
        model.addAttribute("campaigns", campaignService.findAll());
        model.addAttribute("claimCounts", campaignService.claimCounts());
        model.addAttribute("templates", campaignService.findPersonalTemplates());
        model.addAttribute("triggerTypes", CampaignTriggerType.values());
        model.addAttribute("audienceTypes", CampaignAudienceType.values());
    }
}
