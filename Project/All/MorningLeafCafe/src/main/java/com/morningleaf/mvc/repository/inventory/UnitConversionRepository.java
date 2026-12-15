package com.morningleaf.mvc.repository.inventory;

import com.morningleaf.mvc.entity.inventory.Unit;
import com.morningleaf.mvc.entity.inventory.UnitConversion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnitConversionRepository extends JpaRepository<UnitConversion, Integer> {

    List<UnitConversion> findByFromUnitOrToUnitOrderByConversionIdAsc(Unit fromUnit, Unit toUnit);

    void deleteByFromUnit(Unit fromUnit);

    void deleteByFromUnitOrToUnit(Unit fromUnit, Unit toUnit);

    boolean existsByFromUnitOrToUnit(Unit fromUnit, Unit toUnit);
}
