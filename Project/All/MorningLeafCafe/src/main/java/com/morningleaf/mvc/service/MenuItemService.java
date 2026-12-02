package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.util.List;

/** Master menu managed by the Admin (F-AD04). */
public interface MenuItemService {

    List<MenuItem> findAll();

    List<MenuItem> findActive();

    MenuItem getById(Integer id);

    MenuItem save(MenuItemDTO dto);

    void toggleActive(Integer id);

    MenuItemDTO toDto(MenuItem item);
}
