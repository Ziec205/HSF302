package com.morningleaf.mvc.dto.order.response;

import java.util.ArrayList;
import java.util.List;

/** One pickup slot on the kitchen board with its dishes. */
public class KitchenSlotDTO {
    private String slotLabel;
    private List<KitchenRowDTO> rows = new ArrayList<>();

    public KitchenSlotDTO(String slotLabel) {
        this.slotLabel = slotLabel;
    }

    public int getRemainingTotal() {
        int total = 0;
        for (KitchenRowDTO row : rows) {
            total = total + row.getRemaining();
        }
        return total;
    }

    public String getSlotLabel() {
        return slotLabel;
    }

    public List<KitchenRowDTO> getRows() {
        return rows;
    }
}

