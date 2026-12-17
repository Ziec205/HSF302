package com.morningleaf.mvc.dto.menu.request;

import com.morningleaf.mvc.entity.menu.MediaType;
import java.time.LocalDateTime;

/** Media data passed from the service to the dish editor and view. */
public class DishMediaDTO {
    private Integer mediaId;
    private Integer dishId;
    private MediaType mediaType;
    private String url;
    private String caption;
    private int sortOrder;
    private LocalDateTime uploadedAt;

    public Integer getMediaId() { return mediaId; }
    public void setMediaId(Integer mediaId) { this.mediaId = mediaId; }
    public Integer getDishId() { return dishId; }
    public void setDishId(Integer dishId) { this.dishId = dishId; }
    public MediaType getMediaType() { return mediaType; }
    public void setMediaType(MediaType mediaType) { this.mediaType = mediaType; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
}
