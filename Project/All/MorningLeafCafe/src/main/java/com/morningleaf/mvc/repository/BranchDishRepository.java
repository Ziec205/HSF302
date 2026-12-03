package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchDishRepository extends JpaRepository<BranchDish, Integer> {

    List<BranchDish> findByBranchOrderByDishDishNameAsc(Branch branch);

    Optional<BranchDish> findByBranchAndDish(Branch branch, Dish dish);

    boolean existsByDish(Dish dish);
}
