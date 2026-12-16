package com.morningleaf.mvc.controller.customer.order;

import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.RecurringOrderDTO;
import com.morningleaf.mvc.dto.order.response.RecurringOrderViewDTO;
import com.morningleaf.mvc.dto.order.response.RecurringSlotOptionDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.order.RecurringOrder;
import com.morningleaf.mvc.entity.payment.PaymentMethod;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.branch.SlotService;
import com.morningleaf.mvc.service.order.RecurringOrderService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/** F8: Customer weekly recurring order pages (BR32). Exposes only DTOs to Thymeleaf views. */
@Controller
@RequestMapping("/recurring")
public class RecurringOrderController {

    private final RecurringOrderService recurringOrderService;
    private final SlotService slotService;
    private final BranchService branchService;

    public RecurringOrderController(
            RecurringOrderService recurringOrderService,
            SlotService slotService,
            BranchService branchService) {
        this.recurringOrderService = recurringOrderService;
        this.slotService = slotService;
        this.branchService = branchService;
    }

    @GetMapping
    public String list(@ModelAttribute("currentUser") Account customer, Model model) {
        List<RecurringOrderViewDTO> plans = recurringOrderService.findByCustomer(customer).stream()
                .map(RecurringOrderViewDTO::toDto)
                .toList();
        model.addAttribute("plans", plans);
        return "customer/recurring/list";
    }

    @GetMapping("/new")
    public String newForm(HttpSession session, Model model) {
        if (!model.containsAttribute("recurringForm")) {
            RecurringOrderDTO dto = new RecurringOrderDTO();
            dto.setStartDate(LocalDate.now().plusDays(1));
            dto.setPaymentMethod(PaymentMethod.BANK_TRANSFER); // online orders are always paid by QR
            model.addAttribute("recurringForm", dto);
        }
        populateFormModel(session, model);
        return "customer/recurring/form";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("recurringForm") RecurringOrderDTO recurringForm,
            BindingResult bindingResult,
            @ModelAttribute("currentUser") Account customer,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        Cart cart = getSessionCart(session);
        if (bindingResult.hasErrors()) {
            populateFormModel(session, model);
            return "customer/recurring/form";
        }
        try {
            RecurringOrder created = recurringOrderService.create(customer, cart, recurringForm);
            if (cart != null) {
                cart.clear();
            }
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Recurring plan #" + created.getRecurringOrderId() + " has been created.");
            return "redirect:/recurring";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            populateFormModel(session, model);
            return "customer/recurring/form";
        }
    }

    @PostMapping("/{id}/pause")
    public String pause(
            @PathVariable Integer id,
            @ModelAttribute("currentUser") Account customer,
            RedirectAttributes redirectAttributes) {
        recurringOrderService.pause(customer, id);
        redirectAttributes.addFlashAttribute("success", "Recurring plan #" + id + " has been paused.");
        return "redirect:/recurring";
    }

    @PostMapping("/{id}/resume")
    public String resume(
            @PathVariable Integer id,
            @ModelAttribute("currentUser") Account customer,
            RedirectAttributes redirectAttributes) {
        recurringOrderService.resume(customer, id);
        redirectAttributes.addFlashAttribute("success", "Recurring plan #" + id + " has been resumed.");
        return "redirect:/recurring";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(
            @PathVariable Integer id,
            @ModelAttribute("currentUser") Account customer,
            RedirectAttributes redirectAttributes) {
        recurringOrderService.cancel(customer, id);
        redirectAttributes.addFlashAttribute("success", "Recurring plan #" + id + " has been cancelled.");
        return "redirect:/recurring";
    }

    private void populateFormModel(HttpSession session, Model model) {
        Cart cart = getSessionCart(session);
        boolean hasCart = cart != null && !cart.isEmpty() && cart.getBranchId() != null;
        model.addAttribute("hasCart", hasCart);
        model.addAttribute("cartItemCount", hasCart ? cart.getTotalQuantity() : 0);
        model.addAttribute("weekdays", DayOfWeek.values());
        model.addAttribute("minStartDate", LocalDate.now().plusDays(1));

        if (hasCart) {
            Branch branch = branchService.getById(cart.getBranchId());
            List<RecurringSlotOptionDTO> slotOptions = slotService.findByBranch(branch).stream()
                    .filter(PickupSlot::isActive)
                    .map(RecurringSlotOptionDTO::toDto)
                    .toList();
            model.addAttribute("branchName", branch.getBranchName());
            model.addAttribute("slots", slotOptions);
        } else {
            model.addAttribute("branchName", null);
            model.addAttribute("slots", List.of());
        }
    }

    private Cart getSessionCart(HttpSession session) {
        Object attr = session.getAttribute(Cart.SESSION_KEY);
        return attr instanceof Cart c ? c : null;
    }
}
