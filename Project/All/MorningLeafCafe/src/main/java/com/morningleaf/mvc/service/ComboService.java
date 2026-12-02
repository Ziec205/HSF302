package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.util.List;

/** Chain-wide combos with price rule BR08 (F-AD05). */
public interface ComboService {

    List<Combo> findAll();

    List<Combo> findActive();

    Combo getById(Integer id);

    Combo save(ComboDTO dto);

    void toggleActive(Integer id);

    ComboDTO toDto(Combo combo);

    /** Empty form with one line per active menu item. */
    ComboDTO newForm();
}
