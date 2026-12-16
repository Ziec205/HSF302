package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.DishMediaDTO;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/** Pictures and intro videos of a dish; media data is exposed as DTOs. */
public interface DishMediaService {

    List<DishMediaDTO> findByDish(Integer dishId);

    /** Checks type (jpg/png/webp/mp4/webm) and size limits, saves the file, returns the new row. */
    DishMediaDTO upload(Integer dishId, MultipartFile file, String caption);

    /** Deletes the row and handles the associated managed media. */
    void delete(Integer mediaId);

    /** Makes an image the dish thumbnail. */
    void setThumbnail(Integer mediaId);

    void reorder(Integer dishId, List<Integer> mediaIdsInOrder);
}
