package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuItemRepository extends JpaRepository<MenuItem, Integer> {

    List<MenuItem> findAllByOrderByItemNameAsc();

    List<MenuItem> findByActiveTrueOrderByItemNameAsc();

    boolean existsByItemName(String itemName);

    boolean existsByItemNameAndItemIdNot(String itemName, Integer itemId);

    boolean existsByCategory(Category category);
}
