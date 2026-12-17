package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.inventory.response.IngredientNeedDTO;
import com.morningleaf.mvc.dto.order.response.KitchenSlotDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.Dish;

import java.time.LocalDate;
import java.util.List;

public interface KitchenService {

    /** Today's dishes of the branch, summed over orders and grouped by pickup slot. Combos are split into dishes. */
    List<KitchenSlotDTO> findBoard(Branch branch);

    /** Ingredients today's confirmed orders still need (not taken from the stock yet), next to the branch stock. */
    List<IngredientNeedDTO> findIngredientNeeds(Branch branch);

    /** "Done" click: every portion needed right now for this dish in this slot is made. */
    void markDone(Account staff, Integer slotId, Integer dishId);

    /** Puts back the done quantity from before the last "Done" click. */
    void undoDone(Account staff, Integer slotId, Integer dishId);

    /** Portions of the dish the kitchen has made for this slot on this day. 0 when nothing is made yet. */
    int findDoneQuantity(Branch branch, LocalDate day, PickupSlot slot, Dish dish);
}
