package com.morningleaf.mvc.service.impl.menu;

import com.morningleaf.mvc.dto.menu.request.DishDTO;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.dto.menu.request.DishMediaDTO;
import com.morningleaf.mvc.entity.menu.MediaType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.service.menu.DishMediaService;
import com.morningleaf.mvc.service.menu.DishService;
import com.morningleaf.mvc.service.menu.DishEditorService;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DishEditorServiceImpl implements DishEditorService {
    private final DishService dishes;
    private final DishMediaService media;

    public DishEditorServiceImpl(DishService dishes, DishMediaService media) {
        this.dishes = dishes;
        this.media = media;
    }

    @Transactional
    @Override
    public void save(DishDTO form, MultipartFile file, List<Integer> order,
                     List<Integer> deleted, Integer thumbnailId) {
        List<DishMediaDTO> current = form.getDishId() == null ? List.of() : media.findByDish(form.getDishId());
        List<Integer> ids = current.stream().map(DishMediaDTO::getMediaId).toList();
        order = order == null ? List.of() : order;
        deleted = deleted == null ? List.of() : deleted;
        List<Integer> removed = deleted;
        if (order.size() != ids.size() || !new HashSet<>(order).equals(new HashSet<>(ids))
                || !new HashSet<>(ids).containsAll(deleted)) {
            throw new BusinessException("Danh sách ảnh/video đã thay đổi. Vui lòng tải lại trang.");
        }
        if (thumbnailId != null && (deleted.contains(thumbnailId) || current.stream().noneMatch(
                item -> item.getMediaId().equals(thumbnailId) && item.getMediaType() == MediaType.IMAGE))) {
            throw new BusinessException("Vui lòng chọn một ảnh có sẵn làm ảnh chính.");
        }
        Dish dish = dishes.save(form);
        for (Integer id : deleted) media.delete(id);
        List<Integer> remaining = order.stream().filter(id -> !removed.contains(id)).toList();
        media.reorder(dish.getDishId(), remaining);
        if (thumbnailId != null) media.setThumbnail(thumbnailId);
        if (file != null && !file.isEmpty()) {
            DishMediaDTO added = media.upload(dish.getDishId(), file, "");
            if (added.getMediaType() == MediaType.IMAGE && dish.getThumbnailUrl() == null) media.setThumbnail(added.getMediaId());
        }
    }
}
