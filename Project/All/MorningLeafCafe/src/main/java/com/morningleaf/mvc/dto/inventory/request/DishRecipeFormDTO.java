package com.morningleaf.mvc.dto.inventory.request;

import java.util.ArrayList;
import java.util.List;

/** Form wrapper for editing the full ingredient recipe of one Dish. */
public class DishRecipeFormDTO {

    private List<DishRecipeLineDTO> lines = new ArrayList<>();

    public List<DishRecipeLineDTO> getLines() {
        return lines;
    }

    public void setLines(List<DishRecipeLineDTO> lines) {
        this.lines = lines == null ? new ArrayList<>() : lines;
    }
}
