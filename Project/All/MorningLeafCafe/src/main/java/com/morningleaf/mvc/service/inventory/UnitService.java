package com.morningleaf.mvc.service.inventory;

import com.morningleaf.mvc.dto.inventory.request.UnitDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.inventory.Unit;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface UnitService {

    List<Unit> findAll();

    List<Unit> findActive();

    Unit getById(Integer id);

    Unit save(Account admin, UnitDTO dto);

    void toggleActive(Account admin, Integer unitId);

    UnitDTO toDto(Unit unit);

    
    Map<Integer, List<String>> findConversionLabelsByUnit();

    
    Map<Unit, BigDecimal> findReachableFactorsToBase(Unit targetBase);

    
    BigDecimal convert(BigDecimal quantity, Unit from, Unit to);
}
