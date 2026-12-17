package com.morningleaf.mvc.service.order;

import com.morningleaf.mvc.dto.order.response.DeliveryQuote;
import com.morningleaf.mvc.entity.branch.Branch;
import java.math.BigDecimal;
import java.util.List;

public interface DeliveryService {

    DeliveryQuote quote(Branch branch, BigDecimal lat, BigDecimal lng);

    List<DeliveryQuote> deliveringBranches(BigDecimal lat, BigDecimal lng);
}
