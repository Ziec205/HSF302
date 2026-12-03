package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DishMediaRepository extends JpaRepository<DishMedia, Integer> {

    List<DishMedia> findByDishOrderBySortOrderAsc(Dish dish);

    List<DishMedia> findByDishAndMediaTypeOrderBySortOrderAsc(Dish dish, MediaType mediaType);
}
