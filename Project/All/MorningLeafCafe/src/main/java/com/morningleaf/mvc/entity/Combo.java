package com.morningleaf.mvc.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "combos")
public class Combo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "combo_id")
    private Integer comboId;

    @Column(name = "combo_name", nullable = false, unique = true, length = 100)
    private String comboName;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "combo_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal comboPrice;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "combo", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ComboItem> items = new ArrayList<>();

    public Integer getComboId() {
        return comboId;
    }

    public void setComboId(Integer comboId) {
        this.comboId = comboId;
    }

    public String getComboName() {
        return comboName;
    }

    public void setComboName(String comboName) {
        this.comboName = comboName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getComboPrice() {
        return comboPrice;
    }

    public void setComboPrice(BigDecimal comboPrice) {
        this.comboPrice = comboPrice;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<ComboItem> getItems() {
        return items;
    }

    public void setItems(List<ComboItem> items) {
        this.items = items;
    }

    /** BR08: original price = sum of item price x quantity. */
    public BigDecimal getOriginalPrice() {
        BigDecimal total = BigDecimal.ZERO;
        for (ComboItem ci : items) {
            total = total.add(ci.getMenuItem().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }
        return total;
    }

    public BigDecimal getSaving() {
        return getOriginalPrice().subtract(comboPrice).max(BigDecimal.ZERO);
    }

    /** BR05: active and inside the optional date range. */
    public boolean isOrderableOn(LocalDate day) {
        return active
                && (startDate == null || !day.isBefore(startDate))
                && (endDate == null || !day.isAfter(endDate));
    }

}
