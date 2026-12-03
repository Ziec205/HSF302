package com.morningleaf.mvc.repository.menu;

import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.menu.DishMedia;
import com.morningleaf.mvc.entity.menu.MediaType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DishMediaRepository extends JpaRepository<DishMedia, Integer> {

    List<DishMedia> findByDishOrderBySortOrderAsc(Dish dish);

    List<DishMedia> findByDishAndMediaTypeOrderBySortOrderAsc(Dish dish, MediaType mediaType);
}
