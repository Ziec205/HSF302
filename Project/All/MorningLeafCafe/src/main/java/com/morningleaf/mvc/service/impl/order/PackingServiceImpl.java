package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.dto.order.response.PackingLineDTO;
import com.morningleaf.mvc.dto.order.response.PackingOrderDTO;
import com.morningleaf.mvc.dto.order.response.PackingSlotDTO;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderCombo;
import com.morningleaf.mvc.entity.order.OrderDish;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.order.PackingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class PackingServiceImpl implements PackingService {

    private final OrderRepository orderRepository;

    public PackingServiceImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public List<PackingSlotDTO> findSlots(Branch branch) {
        // Same days as the kitchen board: today, then every later day with an order being prepared.
        LocalDate today = LocalDate.now();
        Set<LocalDate> days = new LinkedHashSet<>();
        days.add(today);
        days.addAll(orderRepository.findPickupDatesFrom(branch, today, OrderStatus.PREPARING));

        List<PackingSlotDTO> result = new ArrayList<>();
        for (LocalDate day : days) {
            // Orders come sorted by slot start time, then order id.
            Map<Integer, PackingSlotDTO> slots = new LinkedHashMap<>();
            for (Order order : orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(branch, day)) {
                if (order.getStatus() != OrderStatus.PREPARING) {
                    continue;
                }
                PackingSlotDTO slot = slots.computeIfAbsent(order.getSlot().getSlotId(),
                        id -> new PackingSlotDTO(day, id, order.getSlot().getLabel()));
                slot.getOrders().add(toCard(order));
            }
            result.addAll(slots.values());
        }
        return result;
    }

    /** The order's dishes: single dishes first, then the dishes inside each combo. */
    private static PackingOrderDTO toCard(Order order) {
        PackingOrderDTO card = new PackingOrderDTO(order.getOrderId(), order.getCode(), order.isDelivery(),
                order.getDisplayCustomerName(), order.getNote());
        for (OrderDish line : order.getDishes()) {
            card.getLines().add(new PackingLineDTO(line.getDish().getDishId(), line.getDish().getDishName(),
                    line.getQuantity(), null));
        }
        for (OrderCombo line : order.getCombos()) {
            for (ComboDish item : line.getCombo().getItems()) {
                card.getLines().add(new PackingLineDTO(item.getDish().getDishId(), item.getDish().getDishName(),
                        item.getQuantity() * line.getQuantity(), line.getCombo().getComboName()));
            }
        }
        return card;
    }
}
