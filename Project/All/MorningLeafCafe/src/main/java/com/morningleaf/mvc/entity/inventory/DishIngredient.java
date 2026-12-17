package com.morningleaf.mvc.entity.inventory;

import com.morningleaf.mvc.entity.menu.Dish;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Recipe line linking a Dish to an Ingredient with both display unit/quantity and server-computed base_quantity. */
@Entity
@Table(name = "dish_ingredients")
public class DishIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dish_ingredient_id")
    private Integer dishIngredientId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dish_id", nullable = false)
    private Dish dish;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    /** Set when the recipe line uses a Tier 1 Global Unit (same group as ingredient.baseUnit). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "unit_id")
    private Unit unit;

    /** Set when the recipe line uses a Tier 2 Item-Specific Packaging Unit of the ingredient. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "conversion_id")
    private IngredientUnitConversion conversion;

    /** Pre-computed quantity in ingredient.baseUnit for fast V15 branch stock deduction. */
    @Column(name = "base_quantity", nullable = false, precision = 18, scale = 6)
    private BigDecimal baseQuantity;

    public String getUnitKey() {
        if (unit != null) {
            return "U:" + unit.getUnitId();
        }
        if (conversion != null) {
            return "C:" + conversion.getConversionId();
        }
        return "";
    }

    public String getUnitDisplayLabel() {
        if (unit != null) {
            return unit.getSymbol();
        }
        if (conversion != null) {
            return conversion.getUnitName();
        }
        return "";
    }

    public Integer getDishIngredientId() {
        return dishIngredientId;
    }

    public void setDishIngredientId(Integer dishIngredientId) {
        this.dishIngredientId = dishIngredientId;
    }

    public Dish getDish() {
        return dish;
    }

    public void setDish(Dish dish) {
        this.dish = dish;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public void setIngredient(Ingredient ingredient) {
        this.ingredient = ingredient;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public Unit getUnit() {
        return unit;
    }

    public void setUnit(Unit unit) {
        this.unit = unit;
    }

    public IngredientUnitConversion getConversion() {
        return conversion;
    }

    public void setConversion(IngredientUnitConversion conversion) {
        this.conversion = conversion;
    }

    public BigDecimal getBaseQuantity() {
        return baseQuantity;
    }

    public void setBaseQuantity(BigDecimal baseQuantity) {
        this.baseQuantity = baseQuantity;
    }
}
