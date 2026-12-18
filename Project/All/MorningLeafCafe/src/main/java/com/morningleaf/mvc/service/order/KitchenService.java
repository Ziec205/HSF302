package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.inventory.response.IngredientNeedDTO;
import com.morningleaf.mvc.dto.order.response.KitchenSlotDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.Dish;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface KitchenService {

    /** Dishes the branch cooks for this day, summed over orders and grouped by pickup slot. Combos are split into dishes. */
    List<KitchenSlotDTO> findBoard(Branch branch, LocalDate day);

    default List<KitchenSlotDTO> findBoard(Branch branch) {
        return findBoard(branch, LocalDate.now());
    }

    /**
     * The whole kitchen board: today, then every later day with orders being prepared.
     * An order shows up when staff presses "Start preparing". Days without dishes are left out.
     */
    Map<LocalDate, List<KitchenSlotDTO>> findBoards(Branch branch);

    /** Ingredients the confirmed orders, today and later, will need when staff starts them, next to the branch stock. */
    List<IngredientNeedDTO> findIngredientNeeds(Branch branch);

    /** "Done" click: every portion needed right now for this dish in this slot is made. */
    void markDone(Account staff, LocalDate day, Integer slotId, Integer dishId);

    default void markDone(Account staff, Integer slotId, Integer dishId) {
        markDone(staff, LocalDate.now(), slotId, dishId);
    }

    /** Puts back the done quantity from before the last "Done" click. */
    void undoDone(Account staff, LocalDate day, Integer slotId, Integer dishId);

    default void undoDone(Account staff, Integer slotId, Integer dishId) {
        undoDone(staff, LocalDate.now(), slotId, dishId);
    }

    /** Portions of the dish the kitchen has made for this slot on this day. 0 when nothing is made yet. */
    int findDoneQuantity(Branch branch, LocalDate day, PickupSlot slot, Dish dish);
}
