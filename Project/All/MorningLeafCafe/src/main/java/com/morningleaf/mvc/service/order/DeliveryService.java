package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.DeliveryQuote;
import com.morningleaf.mvc.entity.branch.Branch;

import java.math.BigDecimal;
import java.util.List;

/** Delivery distance, fee and the branches that can deliver to a point. */
public interface DeliveryService {

    /** Straight-line distance in km between two points (Haversine formula). */
    double distanceKm(double lat1, double lng1, double lat2, double lng2);

    /** Distance and fee from the branch to the point; inRange is false when the branch does not deliver there. */
    DeliveryQuote quote(Branch branch, BigDecimal lat, BigDecimal lng);

    /** Branches that deliver to the point, nearest first. */
    List<DeliveryQuote> deliveringBranches(BigDecimal lat, BigDecimal lng);

    /** Throws when the point is not a valid coordinate. */
    void requireValidPoint(BigDecimal lat, BigDecimal lng);
}
