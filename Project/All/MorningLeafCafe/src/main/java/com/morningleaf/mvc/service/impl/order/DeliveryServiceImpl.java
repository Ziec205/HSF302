package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.dto.order.DeliveryQuote;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.service.order.DeliveryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DeliveryServiceImpl implements DeliveryService {

    /** Mean radius of the Earth. */
    private static final double EARTH_RADIUS_KM = 6371.0;

    private final BranchRepository branchRepository;

    public DeliveryServiceImpl(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    /**
     * Haversine: a = sin²(Δφ/2) + cos φ1 · cos φ2 · sin²(Δλ/2), d = 2R · atan2(√a, √(1−a)).
     */
    @Override
    public double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    @Override
    public DeliveryQuote quote(Branch branch, BigDecimal lat, BigDecimal lng) {
        requireValidPoint(lat, lng);
        if (branch.getLatitude() == null || branch.getLongitude() == null) {
            return new DeliveryQuote(branch.getBranchId(), branch.getBranchName(), null,
                    branch.getDeliveryRadiusKm(), branch.getDeliveryFee(), false);
        }
        double km = distanceKm(branch.getLatitude().doubleValue(), branch.getLongitude().doubleValue(),
                lat.doubleValue(), lng.doubleValue());
        BigDecimal distance = BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP);
        boolean inRange = branch.isDelivering() && distance.compareTo(branch.getDeliveryRadiusKm()) <= 0;
        return new DeliveryQuote(branch.getBranchId(), branch.getBranchName(), distance,
                branch.getDeliveryRadiusKm(), branch.getDeliveryFee(), inRange);
    }

    @Override
    public List<DeliveryQuote> deliveringBranches(BigDecimal lat, BigDecimal lng) {
        requireValidPoint(lat, lng);
        return branchRepository.findByStatusOrderByBranchNameAsc(BranchStatus.OPEN).stream()
                .filter(Branch::isDelivering)
                .map(b -> quote(b, lat, lng))
                .filter(DeliveryQuote::isInRange)
                .sorted(Comparator.comparing(DeliveryQuote::getDistanceKm))
                .toList();
    }

    @Override
    public void requireValidPoint(BigDecimal lat, BigDecimal lng) {
        if (lat == null || lng == null) {
            throw new BusinessException("Please pick the delivery location on the map");
        }
        if (lat.abs().compareTo(BigDecimal.valueOf(90)) > 0 || lng.abs().compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new BusinessException("The delivery location is not valid");
        }
    }
}
