package com.morningleaf.mvc.controller.manager.slot;

import com.morningleaf.mvc.dto.branch.request.SlotDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.branch.SlotService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** A2: the manager's pickup slots of their own branch - list with today's bookings, add / edit, on / off, delete (F-BM03). */
@Controller
@RequestMapping("/manager/slots")
public class ManagerSlotController {

    private final SlotService slotService;
    private final AccountService accountService;

    public ManagerSlotController(SlotService slotService, AccountService accountService) {
        this.slotService = slotService;
        this.accountService = accountService;
    }

    /** Slot table; ?edit={id} fills the form with that slot, ?day= shows the bookings of another date. */
    @GetMapping
    public String list(@RequestParam(required = false) Integer edit,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                       Principal principal, Model model) {
        Branch branch = currentBranch(principal);
        SlotDTO form = new SlotDTO();
        if (edit != null && branch != null) {
            form = slotService.toDto(getOwned(branch, edit));
        }
        return showPage(branch, form, day, model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") SlotDTO form, BindingResult binding,
                       Principal principal, Model model, RedirectAttributes redirect) {
        Branch branch = currentBranch(principal);
        if (binding.hasErrors()) {
            model.addAttribute("error", "Chưa lưu được khung giờ. Vui lòng sửa các ô được đánh dấu.");
            return showPage(branch, form, null, model);
        }
        try {
            PickupSlot slot = slotService.save(branch, form);
            redirect.addFlashAttribute("success", (form.getSlotId() == null ? "Đã thêm khung giờ " : "Đã cập nhật khung giờ ") + slot.getLabel());
            return "redirect:/manager/slots";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return showPage(branch, form, null, model);
        }
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        Branch branch = currentBranch(principal);
        slotService.toggleActive(branch, id);
        PickupSlot slot = slotService.getById(id);
        redirect.addFlashAttribute("success", "Khung giờ " + slot.getLabel() + (slot.isActive() ? " đã được bật" : " đã tắt"));
        return "redirect:/manager/slots";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        Branch branch = currentBranch(principal);
        String label = getOwned(branch, id).getLabel();
        slotService.delete(branch, id);
        redirect.addFlashAttribute("success", "Đã xóa khung giờ " + label);
        return "redirect:/manager/slots";
    }

    // ------------------------------------------------------------------ helpers

    private String showPage(Branch branch, SlotDTO form, LocalDate day, Model model) {
        LocalDate shownDay = day == null ? LocalDate.now() : day;
        model.addAttribute("branch", branch);
        model.addAttribute("form", form);
        model.addAttribute("day", shownDay);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("slots", branch == null ? List.of() : slotService.usageOn(branch, shownDay));
        return "manager/operations/slots";
    }

    /** A manager only sees the slots of the branch they manage. */
    private PickupSlot getOwned(Branch branch, Integer slotId) {
        PickupSlot slot = slotService.getById(slotId);
        if (branch == null || !Objects.equals(slot.getBranch().getBranchId(), branch.getBranchId())) {
            throw new NotFoundException("Không tìm thấy khung giờ nhận");
        }
        return slot;
    }

    private Branch currentBranch(Principal principal) {
        Account manager = accountService.getByUsername(principal.getName());
        return manager.getBranch();
    }
}
