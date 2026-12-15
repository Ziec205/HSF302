package com.morningleaf.mvc.repository.inventory;

import com.morningleaf.mvc.entity.inventory.Unit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnitRepository extends JpaRepository<Unit, Integer> {

    List<Unit> findAllByOrderByUnitIdDesc();

    List<Unit> findByActiveTrueOrderByUnitNameAsc();

    boolean existsByUnitNameIgnoreCase(String unitName);

    boolean existsByUnitNameIgnoreCaseAndUnitIdNot(String unitName, Integer unitId);

    boolean existsBySymbolIgnoreCase(String symbol);

    boolean existsBySymbolIgnoreCaseAndUnitIdNot(String symbol, Integer unitId);
}
