package com.morningleaf.mvc.service.impl.menu;

import com.morningleaf.mvc.dto.menu.request.DishDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.menu.Category;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.account.AccountRepository;
import com.morningleaf.mvc.repository.menu.CategoryRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.service.menu.DishService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DishServiceImpl implements DishService {
    private final DishRepository dishRepository;
    private final CategoryRepository categoryRepository;
    private final AccountRepository accountRepository;

    public DishServiceImpl(DishRepository dishRepository, CategoryRepository categoryRepository,
                           AccountRepository accountRepository) {
        this.dishRepository = dishRepository;
        this.categoryRepository = categoryRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    public List<Dish> findAll() {
        requireAdmin();
        return dishRepository.findAllByOrderByDishNameAsc();
    }

    @Override
    public List<Dish> findActive() {
        requireAdmin();
        return dishRepository.findByActiveTrueOrderByDishNameAsc();
    }

    @Override
    public Dish getById(Integer id) {
        requireAdmin();
        if (id == null) {
            throw new NotFoundException("Dish not found");
        }
        return dishRepository.findById(id).orElseThrow(() -> new NotFoundException("Dish not found"));
    }

    @Override
    @Transactional
    public Dish save(DishDTO dto) {
        Account admin = requireAdmin();
        if (dto == null || dto.getDishName() == null || dto.getDishName().isBlank()
                || dto.getDishName().length() > 100
                || (dto.getDescription() != null && dto.getDescription().length() > 500)
                || (dto.getThumbnailUrl() != null && dto.getThumbnailUrl().length() > 500)
                || dto.getCategoryId() == null || dto.getPrice() == null
                || dto.getPrice().compareTo(BigDecimal.ZERO) <= 0
                || dto.getPrice().scale() > 2
                || dto.getPrice().precision() - dto.getPrice().scale() > 8) {
            throw new BusinessException("A valid dish name, category, description, image URL and price are required");
        }

        Integer id = dto.getDishId();
        Dish dish = id == null ? new Dish() : getById(id);
        boolean duplicate = id == null ? dishRepository.existsByDishName(dto.getDishName())
                : dishRepository.existsByDishNameAndDishIdNot(dto.getDishName(), id);
        if (duplicate) {
            throw new BusinessException("Dish name already exists");
        }
        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new NotFoundException("Category not found"));
        if (!category.isActive()) {
            throw new BusinessException("Category is inactive");
        }

        dish.setDishName(dto.getDishName());
        dish.setDescription(dto.getDescription());
        dish.setPrice(dto.getPrice());
        dish.setThumbnailUrl(dto.getThumbnailUrl());
        dish.setCategory(category);
        dish.setActive(dto.isActive());
        if (id == null) {
            dish.setCreatedBy(admin);
        }
        return dishRepository.save(dish);
    }

    @Override
    @Transactional
    public void toggleActive(Integer id) {
        requireAdmin();
        Dish dish = getById(id);
        dish.setActive(!dish.isActive());
    }

    @Override
    public DishDTO toDto(Dish dish) {
        requireAdmin();
        DishDTO dto = new DishDTO();
        dto.setDishId(dish.getDishId());
        dto.setDishName(dish.getDishName());
        dto.setDescription(dish.getDescription());
        dto.setPrice(dish.getPrice());
        dto.setThumbnailUrl(dish.getThumbnailUrl());
        dto.setCategoryId(dish.getCategory().getCategoryId());
        dto.setActive(dish.isActive());
        return dto;
    }

    private Account requireAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            throw new AccessDeniedException("Admin access is required");
        }
        Account account = accountRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Admin account not found"));
        if (account.getRole() != Role.ADMIN || account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccessDeniedException("Admin access is required");
        }
        return account;
    }
}
