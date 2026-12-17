package com.morningleaf.mvc.service.impl.menu;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.menu.request.DishMediaDTO;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.menu.DishMedia;
import com.morningleaf.mvc.entity.menu.MediaType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.menu.DishMediaRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.service.menu.DishMediaService;
import com.morningleaf.mvc.service.menu.DishService;
import com.morningleaf.mvc.service.menu.CloudMediaStorage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class DishMediaServiceImpl implements DishMediaService {
    private static final Logger log = LoggerFactory.getLogger(DishMediaServiceImpl.class);
    private static final long MB = 1024L * 1024;
    private final DishMediaRepository mediaRepository;
    private final DishRepository dishRepository;
    private final DishService dishService;
    private final Path uploadRoot;
    private final CloudMediaStorage cloudStorage;

    public DishMediaServiceImpl(DishMediaRepository mediaRepository, DishRepository dishRepository,
                                DishService dishService, AppSettings settings, CloudMediaStorage cloudStorage) {
        this.mediaRepository = mediaRepository;
        this.dishRepository = dishRepository;
        this.dishService = dishService;
        this.uploadRoot = Path.of(settings.getUploadDir()).toAbsolutePath().normalize();
        this.cloudStorage = cloudStorage;
    }

    @Override
    public List<DishMediaDTO> findByDish(Integer dishId) {
        // Read-only and public (customer dish page, P5): not dishService.getById, which is admin-only
        Dish existing = dishRepository.findById(dishId).orElse(null);
        if (existing == null) {
            throw new NotFoundException("Không tìm thấy món.");
        }
        return mediaRepository.findByDishOrderBySortOrderAsc(existing).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public DishMediaDTO upload(Integer dishId, MultipartFile file, String caption) {
        Dish dish = dishService.getById(dishId);
        if (file == null || file.isEmpty()) throw new BusinessException("Vui lòng chọn tệp để tải lên.");
        if (caption != null && caption.length() > 255) throw new BusinessException("Chú thích không được quá 255 ký tự.");
        String name = file.getOriginalFilename();
        String extension = name == null || !name.contains(".") ? "" : name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        boolean image = List.of("jpg", "jpeg", "png", "webp").contains(extension);
        boolean video = List.of("mp4", "webm").contains(extension);
        if (!image && !video) throw new BusinessException("Không hỗ trợ loại tệp này.");
        if (file.getSize() > (image ? 5 * MB : 20 * MB)) throw new BusinessException("Tệp vượt quá dung lượng cho phép.");
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(4096);
            if (!matches(extension, header)) throw new BusinessException("Nội dung tệp không khớp với định dạng.");
        } catch (IOException ex) { throw new BusinessException("Không đọc được tệp đã tải lên."); }
        if (List.of("jpg", "jpeg", "png").contains(extension)) {
            try (InputStream in = file.getInputStream()) {
                if (javax.imageio.ImageIO.read(in) == null) throw new BusinessException("Tệp ảnh không hợp lệ.");
            } catch (IOException ex) { throw new BusinessException("Tệp ảnh không hợp lệ."); }
        }
        String publicId = "morningleaf/dishes/" + dishId + "/" + UUID.randomUUID();
        String resourceType = image ? "image" : "video";
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) deleteCloudAsset(cloudStorage.cloudName(), publicId, resourceType);
                else if (status != STATUS_COMMITTED) log.warn("Cloud upload transaction outcome unknown; review asset cloud={} publicId={} type={}", cloudStorage.cloudName(), publicId, resourceType);
            }
        });
        String url = cloudStorage.upload(file, publicId, resourceType);
        List<DishMedia> existing = mediaRepository.findByDishOrderBySortOrderAsc(dish);
        DishMedia media = new DishMedia();
        media.setDish(dish);
        media.setMediaType(image ? MediaType.IMAGE : MediaType.VIDEO);
        media.setUrl(url);
        media.setCloudPublicId(publicId);
        media.setCloudName(cloudStorage.cloudName());
        media.setCaption(caption == null || caption.isBlank() ? null : caption.trim());
        media.setSortOrder(existing.stream().mapToInt(DishMedia::getSortOrder).max().orElse(-1) + 1);
        return toDto(mediaRepository.save(media));
    }

    @Override
    @Transactional
    public void delete(Integer mediaId) {
        DishMedia media = getMedia(mediaId);
        if (media.getCloudPublicId() != null && !media.isCloudShared()) {
            if (media.getCloudName() == null || media.getCloudName().isBlank()) throw new BusinessException("Không xác định được chủ sở hữu ảnh/video.");
            String cloudName = media.getCloudName();
            String publicId = media.getCloudPublicId();
            String resourceType = media.getMediaType() == MediaType.IMAGE ? "image" : "video";
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) deleteCloudAsset(cloudName, publicId, resourceType);
                    else if (status != STATUS_ROLLED_BACK) log.warn("Cloud delete transaction outcome unknown; review asset cloud={} publicId={} type={}", cloudName, publicId, resourceType);
                }
            });
        }
        Dish dish = dishService.getById(media.getDish().getDishId());
        if (media.getUrl().equals(dish.getThumbnailUrl())) {
            String next = mediaRepository.findByDishAndMediaTypeOrderBySortOrderAsc(dish, MediaType.IMAGE).stream()
                    .filter(item -> !item.getMediaId().equals(mediaId)).map(DishMedia::getUrl).findFirst().orElse(null);
            dish.setThumbnailUrl(next);
            dishRepository.save(dish);
        }
        Path ownedFile = ownedFile(media);
        Path stagedFile = null;
        if (ownedFile != null && Files.exists(ownedFile)) {
            stagedFile = ownedFile.resolveSibling(ownedFile.getFileName() + ".deleting-" + UUID.randomUUID());
            try { Files.move(ownedFile, stagedFile); }
            catch (IOException ex) { throw new BusinessException("Không xóa được tệp ảnh/video."); }
            Path pendingFile = stagedFile;
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) deleteFile(pendingFile);
                    else try { Files.move(pendingFile, ownedFile); }
                    catch (IOException ex) { log.error("Failed to restore media file {}", ownedFile, ex); }
                }
            });
        }
        mediaRepository.delete(media);
    }

    @Override
    @Transactional
    public void setThumbnail(Integer mediaId) {
        DishMedia media = getMedia(mediaId);
        Dish dish = dishService.getById(media.getDish().getDishId());
        if (media.getMediaType() != MediaType.IMAGE) throw new BusinessException("Chỉ ảnh mới được làm ảnh đại diện.");
        dish.setThumbnailUrl(media.getUrl());
        dishRepository.save(dish);
    }

    @Override
    @Transactional
    public void reorder(Integer dishId, List<Integer> mediaIdsInOrder) {
        Dish dish = dishService.getById(dishId);
        List<DishMedia> items = mediaRepository.findByDishOrderBySortOrderAsc(dish);
        if (mediaIdsInOrder == null || mediaIdsInOrder.size() != items.size()
                || new HashSet<>(mediaIdsInOrder).size() != items.size()
                || !new HashSet<>(mediaIdsInOrder).equals(new HashSet<>(items.stream().map(DishMedia::getMediaId).toList()))) {
            throw new BusinessException("Thứ tự ảnh/video không hợp lệ.");
        }
        var byId = new java.util.HashMap<Integer, DishMedia>();
        items.forEach(item -> byId.put(item.getMediaId(), item));
        List<DishMedia> ordered = new ArrayList<>();
        for (int i = 0; i < mediaIdsInOrder.size(); i++) { DishMedia item = byId.get(mediaIdsInOrder.get(i)); item.setSortOrder(i); ordered.add(item); }
        mediaRepository.saveAll(ordered);
    }

    private DishMedia getMedia(Integer id) { return mediaRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy ảnh/video.")); }
    private DishMediaDTO toDto(DishMedia media) {
        DishMediaDTO dto = new DishMediaDTO();
        dto.setMediaId(media.getMediaId());
        dto.setDishId(media.getDish().getDishId());
        dto.setMediaType(media.getMediaType());
        dto.setUrl(media.getUrl());
        dto.setCaption(media.getCaption());
        dto.setSortOrder(media.getSortOrder());
        dto.setUploadedAt(media.getUploadedAt());
        return dto;
    }
    private void deleteCloudAsset(String cloudName, String publicId, String resourceType) {
        if (!cloudName.equals(cloudStorage.cloudName())) {
            log.warn("Cloud media requires manual cleanup: configured cloud differs; cloud={} publicId={} type={}", cloudName, publicId, resourceType);
            return;
        }
        try {
            if (!cloudStorage.destroy(publicId, resourceType))
                log.warn("Cloud media cleanup returned an unexpected result; review cloud={} publicId={} type={}", cloudName, publicId, resourceType);
        } catch (Exception ex) {
            log.warn("Cloud media cleanup failed; review cloud={} publicId={} type={} error={}", cloudName, publicId, resourceType, ex.getClass().getSimpleName());
        }
    }
    private Path ownedFile(DishMedia media) {
        String prefix = "/uploads/dishes/" + media.getDish().getDishId() + "/";
        String url = media.getUrl();
        if (!url.startsWith(prefix)) return null;
        String filename = url.substring(prefix.length());
        if (!filename.matches("[0-9a-fA-F-]{36}\\.(jpg|jpeg|png|webp|mp4|webm)")) return null;
        Path path = uploadRoot.resolve("dishes").resolve(media.getDish().getDishId().toString()).resolve(filename).normalize();
        return path.startsWith(uploadRoot) ? path : null;
    }
    private void deleteFile(Path file) { try { Files.deleteIfExists(file); } catch (IOException ex) { log.error("Failed to remove managed media file {}", file, ex); } }
    private boolean matches(String ext, byte[] b) {
        if (b.length < 12) return false;
        return switch (ext) {
            case "jpg", "jpeg" -> (b[0] & 255) == 255 && (b[1] & 255) == 216 && (b[2] & 255) == 255;
            case "png" -> (b[0] & 255) == 137 && b[1] == 80 && b[2] == 78 && b[3] == 71 && b[4] == 13 && b[5] == 10 && b[6] == 26 && b[7] == 10;
            case "webp" -> ascii(b, 0, "RIFF") && ascii(b, 8, "WEBP");
            case "mp4" -> ascii(b, 4, "ftyp");
            case "webm" -> (b[0] & 255) == 0x1a && (b[1] & 255) == 0x45 && (b[2] & 255) == 0xdf && (b[3] & 255) == 0xa3 && new String(b, java.nio.charset.StandardCharsets.ISO_8859_1).contains("webm");
            default -> false;
        };
    }
    private boolean ascii(byte[] bytes, int offset, String expected) { for (int i = 0; i < expected.length(); i++) if (bytes[offset+i] != (byte) expected.charAt(i)) return false; return true; }
}
