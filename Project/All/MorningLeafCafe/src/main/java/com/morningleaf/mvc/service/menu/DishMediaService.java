package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.menu.DishMedia;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/** Pictures and intro videos of a dish. Files are stored in app.upload.dir, rows keep the URL. */
public interface DishMediaService {

    List<DishMedia> findByDish(Dish dish);

    /** Checks type (jpg/png/webp/mp4/webm) and size limits, saves the file, returns the new row. */
    DishMedia upload(Integer dishId, MultipartFile file, String caption);

    /** Deletes the row and the file on disk. */
    void delete(Integer mediaId);

    /** Makes an image the dish thumbnail. */
    void setThumbnail(Integer mediaId);

    void reorder(Integer dishId, List<Integer> mediaIdsInOrder);
}
