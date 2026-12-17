package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.dto.order.response.DeliveryQuote;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.service.order.DeliveryService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DeliveryServiceImpl implements DeliveryService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final BranchRepository branchRepository;

    public DeliveryServiceImpl(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    @Override
    public DeliveryQuote quote(Branch branch, BigDecimal lat, BigDecimal lng) {
        if (branch == null) {
            throw new BusinessException("Không tìm thấy chi nhánh");
        }
        if (lat == null || lng == null) {
            throw new BusinessException("Vui lòng chọn vị trí giao hàng trên bản đồ");
        }
        if (!branch.isDelivering() || branch.getLatitude() == null || branch.getLongitude() == null) {
            return new DeliveryQuote(branch.getBranchId(), branch.getBranchName(),
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false);
        }

        BigDecimal distanceKm = haversineKm(branch.getLatitude(), branch.getLongitude(), lat, lng);
        BigDecimal radiusKm = branch.getDeliveryRadiusKm() != null ? branch.getDeliveryRadiusKm() : BigDecimal.ZERO;
        boolean inRange = distanceKm.compareTo(radiusKm) <= 0;
        BigDecimal fee = branch.getDeliveryFee() != null ? branch.getDeliveryFee() : BigDecimal.ZERO;

        return new DeliveryQuote(branch.getBranchId(), branch.getBranchName(), distanceKm, radiusKm, fee, inRange);
    }

    @Override
    public List<DeliveryQuote> deliveringBranches(BigDecimal lat, BigDecimal lng) {
        if (lat == null || lng == null) {
            return List.of();
        }
        return branchRepository.findByStatusOrderByBranchNameAsc(BranchStatus.OPEN).stream()
                .filter(Branch::isDelivering)
                .map(b -> quote(b, lat, lng))
                .filter(DeliveryQuote::isInRange)
                .sorted(Comparator.comparing(DeliveryQuote::getDistanceKm))
                .toList();
    }

    private static BigDecimal haversineKm(BigDecimal lat1, BigDecimal lng1, BigDecimal lat2, BigDecimal lng2) {
        double dLat = Math.toRadians(lat2.doubleValue() - lat1.doubleValue());
        double dLng = Math.toRadians(lng2.doubleValue() - lng1.doubleValue());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1.doubleValue())) * Math.cos(Math.toRadians(lat2.doubleValue()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return BigDecimal.valueOf(EARTH_RADIUS_KM * c).setScale(2, RoundingMode.HALF_UP);
    }
}
