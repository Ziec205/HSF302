package com.morningleaf.mvc.dto.menu.response;

import com.morningleaf.mvc.dto.order.request.CartLine;
import java.math.BigDecimal;
import java.util.List;

/** One card on the branch menu: a menu item or a combo, with today's availability. */
public class MenuEntryView {

    private CartLine.Type type;
    private Integer id;
    private String name;
    private String description;
    private String imageUrl;
    /** FOOD, DRINK or COMBO - used for the menu tabs. */
    private String group;
    private String categoryName;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private boolean available;
    private int remaining;
    private List<String> includes;

    public CartLine.Type getType() {
        return type;
    }

    public void setType(CartLine.Type type) {
        this.type = type;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public int getRemaining() {
        return remaining;
    }

    public void setRemaining(int remaining) {
        this.remaining = remaining;
    }

    public List<String> getIncludes() {
        return includes;
    }

    public void setIncludes(List<String> includes) {
        this.includes = includes;
    }

    public boolean isCombo() {
        return type == CartLine.Type.COMBO;
    }

    public BigDecimal getSaving() {
        if (originalPrice == null || price == null) {
            return BigDecimal.ZERO;
        }
        return originalPrice.subtract(price).max(BigDecimal.ZERO);
    }
}
