package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.response.PackingSlotDTO;
import com.morningleaf.mvc.entity.branch.Branch;

import java.util.List;

/** Staff packing page: the orders being prepared, card by card, so staff can bag them and mark them ready. */
public interface PackingService {

    /** Orders in "Preparing" from today on, grouped by pickup day and slot (soonest first). Combos are split into dishes. */
    List<PackingSlotDTO> findSlots(Branch branch);
}
