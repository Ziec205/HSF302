package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.DishDTO;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface DishEditorService {
    void save(DishDTO form, MultipartFile file, List<Integer> order, List<Integer> deleted, Integer thumbnailId);
}
