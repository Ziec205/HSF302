package com.morningleaf.mvc.repository.menu;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.BranchDish;
import com.morningleaf.mvc.entity.menu.Dish;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchDishRepository extends JpaRepository<BranchDish, Integer> {

    List<BranchDish> findByBranchOrderByDishDishNameAsc(Branch branch);

    Optional<BranchDish> findByBranchAndDish(Branch branch, Dish dish);

    boolean existsByDish(Dish dish);
}
