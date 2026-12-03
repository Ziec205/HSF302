package com.morningleaf.mvc.repository.menu;

import com.morningleaf.mvc.entity.menu.Category;
import com.morningleaf.mvc.entity.menu.Dish;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DishRepository extends JpaRepository<Dish, Integer> {

    List<Dish> findAllByOrderByDishNameAsc();

    List<Dish> findByActiveTrueOrderByDishNameAsc();

    List<Dish> findByCategoryAndActiveTrueOrderByDishNameAsc(Category category);

    boolean existsByDishName(String dishName);

    boolean existsByDishNameAndDishIdNot(String dishName, Integer dishId);

    boolean existsByCategory(Category category);
}
