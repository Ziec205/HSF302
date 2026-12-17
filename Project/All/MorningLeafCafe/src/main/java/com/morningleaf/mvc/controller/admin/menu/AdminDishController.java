package com.morningleaf.mvc.controller.admin.menu;

import com.morningleaf.mvc.dto.menu.request.DishDTO;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.dto.menu.request.DishMediaDTO;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.service.inventory.DishRecipeService;
import com.morningleaf.mvc.service.menu.CategoryService;
import com.morningleaf.mvc.service.menu.DishService;
import com.morningleaf.mvc.service.menu.DishMediaService;
import com.morningleaf.mvc.service.menu.DishEditorService;
import jakarta.validation.Valid;
import java.util.Comparator;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin/dishes")
public class AdminDishController {
    private final DishService dishService;
    private final CategoryService categoryService;
    private final DishMediaService mediaService;
    private final DishEditorService editorService;
    private final DishRecipeService dishRecipeService;

    public AdminDishController(DishService dishService, CategoryService categoryService,
                               DishMediaService mediaService, DishEditorService editorService,
                               DishRecipeService dishRecipeService) {
        this.dishService = dishService;
        this.categoryService = categoryService;
        this.mediaService = mediaService;
        this.editorService = editorService;
        this.dishRecipeService = dishRecipeService;
    }

    @GetMapping
    public String page(@RequestParam(required = false) Integer categoryId,
                       @RequestParam(required = false) Integer edit,
                       @RequestParam(defaultValue = "false") boolean create, Model model) {
        Dish dish = edit == null ? null : dishService.getById(edit);
        List<DishMediaDTO> mediaItems = dish == null ? List.of() : mediaService.findByDish(dish.getDishId());
        model.addAttribute("form", dish == null ? new DishDTO() : dishService.toDto(dish));
        model.addAttribute("mediaItems", mediaItems);
        model.addAttribute("removedMedia", List.of());
        model.addAttribute("selectedThumbnailId", dish == null ? null : mediaItems.stream()
                .filter(item -> item.getUrl().equals(dish.getThumbnailUrl())).map(DishMediaDTO::getMediaId).findFirst().orElse(null));
        model.addAttribute("formOpen", create || edit != null);
        populatePage(model, categoryId);
        return "admin/menu/dishes";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") DishDTO form, BindingResult result,
                         @RequestParam(value = "file", required = false) MultipartFile file,
                         Model model, RedirectAttributes redirect) {
        form.setDishId(null);
        form.setThumbnailUrl(null);
        form.setActive(true);
        return save(form, result, file, null, null, null, model, redirect);
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Integer id, @Valid @ModelAttribute("form") DishDTO form,
                       BindingResult result, @RequestParam(value = "file", required = false) MultipartFile file,
                       @RequestParam(value = "mediaOrder", required = false) List<Integer> mediaOrder,
                       @RequestParam(value = "deleteMedia", required = false) List<Integer> deleteMedia,
                       @RequestParam(value = "thumbnailId", required = false) Integer thumbnailId,
                       Model model, RedirectAttributes redirect) {
        Dish existing = dishService.getById(id);
        form.setDishId(id);
        form.setThumbnailUrl(existing.getThumbnailUrl());
        form.setActive(existing.isActive());
        return save(form, result, file, mediaOrder, deleteMedia, thumbnailId, model, redirect);
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes redirect) {
        dishService.toggleActive(id);
        redirect.addFlashAttribute("success", "Đã cập nhật trạng thái hiển thị món.");
        return "redirect:/admin/dishes";
    }

    @GetMapping("/{id}/media")
    public String media(@PathVariable Integer id, Model model) {
        dishService.getById(id);
        return "redirect:/admin/dishes?edit=" + id;
    }

    @PostMapping("/{id}/media/upload")
    public String upload(@PathVariable Integer id, @RequestParam("file") MultipartFile file,
                         @RequestParam(defaultValue = "") String caption, RedirectAttributes redirect) {
        try { mediaService.upload(id, file, caption); redirect.addFlashAttribute("success", "Đã tải tệp lên."); }
        catch (BusinessException ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/admin/dishes/" + id + "/media";
    }

    @PostMapping("/{id}/media/{mediaId}/{action}")
    public String changeMedia(@PathVariable Integer id, @PathVariable Integer mediaId,
                              @PathVariable String action, RedirectAttributes redirect) {
        Dish dish = dishService.getById(id);
        List<DishMediaDTO> media = mediaService.findByDish(dish.getDishId());
        int index = -1;
        for (int i = 0; i < media.size(); i++) if (media.get(i).getMediaId().equals(mediaId)) { index = i; break; }
        if (index < 0) throw new NotFoundException("Không tìm thấy ảnh/video của món này.");
        try {
            switch (action) {
                case "delete" -> mediaService.delete(mediaId);
                case "thumbnail" -> mediaService.setThumbnail(mediaId);
                case "up", "down" -> {
                    int other = index + (action.equals("up") ? -1 : 1);
                    if (other < 0 || other >= media.size()) throw new BusinessException("Không thể di chuyển ảnh/video thêm nữa.");
                    List<Integer> ids = new ArrayList<>(media.stream().map(DishMediaDTO::getMediaId).toList());
                    java.util.Collections.swap(ids, index, other);
                    mediaService.reorder(id, ids);
                }
                default -> throw new NotFoundException("Thao tác không hợp lệ.");
            }
            redirect.addFlashAttribute("success", "Đã cập nhật ảnh/video.");
        } catch (BusinessException ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/admin/dishes/" + id + "/media";
    }

    private String save(DishDTO form, BindingResult result, MultipartFile file, List<Integer> order,
                        List<Integer> deleted, Integer thumbnailId, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                editorService.save(form, file, order, deleted, thumbnailId);
                redirect.addFlashAttribute("success", "Đã lưu món.");
                return "redirect:/admin/dishes";
            } catch (BusinessException | NotFoundException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("formOpen", true);
        List<DishMediaDTO> items = form.getDishId() == null ? List.of() : mediaService.findByDish(form.getDishId());
        if (order != null && order.size() == items.size()
                && new java.util.HashSet<>(order).equals(new java.util.HashSet<>(items.stream().map(DishMediaDTO::getMediaId).toList()))) {
            items = items.stream().sorted(Comparator.comparingInt(item -> order.indexOf(item.getMediaId()))).toList();
        }
        model.addAttribute("mediaItems", items);
        model.addAttribute("removedMedia", deleted == null ? List.of() : deleted);
        model.addAttribute("selectedThumbnailId", thumbnailId);
        if (file != null && !file.isEmpty()) model.addAttribute("fileNotice", "Vui lòng chọn lại tệp trước khi lưu.");
        populatePage(model, null);
        return "admin/menu/dishes";
    }

    private void populatePage(Model model, Integer categoryId) {
        var dishes = dishService.findAll().stream()
                .filter(dish -> categoryId == null || categoryId.equals(dish.getCategory().getCategoryId()))
                .sorted(Comparator.comparing(Dish::getDishId).reversed())
                .toList();
        model.addAttribute("dishes", dishes);
        model.addAttribute("recipeCounts", dishRecipeService.countByDishIds(dishes.stream().map(Dish::getDishId).toList()));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("selectedCategory", categoryId);
    }
}
