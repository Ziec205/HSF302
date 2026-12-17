package com.morningleaf.mvc.service.menu;

import com.morningleaf.mvc.dto.menu.request.DishMediaDTO;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface DishMediaService {

    List<DishMediaDTO> findByDish(Integer dishId);

    
    DishMediaDTO upload(Integer dishId, MultipartFile file, String caption);

    
    void delete(Integer mediaId);

    
    void setThumbnail(Integer mediaId);

    void reorder(Integer dishId, List<Integer> mediaIdsInOrder);
}
