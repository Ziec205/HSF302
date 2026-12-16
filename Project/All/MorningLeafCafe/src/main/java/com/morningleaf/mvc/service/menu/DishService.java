package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.DishDTO;
import com.morningleaf.mvc.entity.menu.Dish;
import java.util.List;

/** Master menu managed by the Admin (F-AD04). */
public interface DishService {

    List<Dish> findAll();

    List<Dish> findActive();

    Dish getById(Integer id);

    Dish save(DishDTO dto);

    void toggleActive(Integer id);

    DishDTO toDto(Dish dish);
}
