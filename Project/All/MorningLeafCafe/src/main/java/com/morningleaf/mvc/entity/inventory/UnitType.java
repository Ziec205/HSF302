package com.morningleaf.mvc.entity.inventory;

/** Physical dimension or packaging classification of a measurement unit. */
public enum UnitType {
    MASS("Mass"),
    VOLUME("Volume"),
    COUNT("Count"),
    PACKAGING("Packaging");

    private final String label;

    UnitType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Physical dimensions (MASS, VOLUME, COUNT) cannot be converted into one another. */
    public boolean isPhysical() {
        return this != PACKAGING;
    }
}
