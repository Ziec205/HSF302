package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComboRepository extends JpaRepository<Combo, Integer> {

    List<Combo> findAllByOrderByComboNameAsc();

    List<Combo> findByActiveTrueOrderByComboNameAsc();

    boolean existsByComboName(String comboName);

    boolean existsByComboNameAndComboIdNot(String comboName, Integer comboId);

    @Query("select count(ci) > 0 from ComboItem ci where ci.menuItem = :item")
    boolean isItemUsedInCombo(@Param("item") MenuItem item);
}
