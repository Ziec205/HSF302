package com.morningleaf.mvc.service.inventory;

import com.morningleaf.mvc.dto.inventory.request.UnitDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.inventory.Unit;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Manages measurement units and the N-N unit_conversions graph with 4-tier validation. */
public interface UnitService {

    List<Unit> findAll();

    List<Unit> findActive();

    Unit getById(Integer id);

    Unit save(Account admin, UnitDTO dto);

    void toggleActive(Account admin, Integer unitId);

    UnitDTO toDto(Unit unit);

    /** Human-readable direct conversion chips per unitId (both outgoing and inferred reverse). */
    Map<Integer, List<String>> findConversionLabelsByUnit();

    /**
     * Returns all active units reachable from targetBase via the N-N conversion graph,
     * mapped to their multiplier into targetBase (1 unit = factor * targetBase).
     */
    Map<Unit, BigDecimal> findReachableFactorsToBase(Unit targetBase);

    /** Converts quantity from one unit to another via the N-N conversion graph; rejects incompatible or disconnected units. */
    BigDecimal convert(BigDecimal quantity, Unit from, Unit to);
}
