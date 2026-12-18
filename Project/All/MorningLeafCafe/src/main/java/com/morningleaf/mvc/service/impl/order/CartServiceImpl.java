package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.menu.response.MenuEntryView;
import com.morningleaf.mvc.dto.order.request.Cart;
import com.morningleaf.mvc.dto.order.request.CartLine;
import com.morningleaf.mvc.dto.order.response.CartView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.service.menu.BranchMenuService;
import com.morningleaf.mvc.service.order.CartService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly=true)
public class CartServiceImpl implements CartService {
    private static final int MIN_QUANTITY = 1;
    private static final int MAX_QUANTITY_PER_LINE = 50;

    private final BranchRepository branchRepository;
    private final DishRepository dishRepository;
    private final ComboRepository comboRepository;
    private final BranchMenuService branchMenuService;
    private final AppSettings appSettings;

    public CartServiceImpl(BranchRepository branchRepository, DishRepository dishRepository, ComboRepository comboRepository, BranchMenuService branchMenuService, AppSettings appSettings) {
        this.branchRepository = branchRepository;
        this.dishRepository = dishRepository;
        this.comboRepository = comboRepository;
        this.branchMenuService = branchMenuService;
        this.appSettings = appSettings;
    }

    @Override
    public void add(Cart cart, Integer branchId, CartLine.Type type, Integer refId, int quantity) {
        requireCart(cart);
        if (type == null || refId == null) {
            throw new BusinessException("Vui lòng chọn món hoặc combo.");
        }
        if (quantity < MIN_QUANTITY) {
            throw new BusinessException("Số lượng tối thiểu là " + MIN_QUANTITY + ".");
        }
        if (quantity > MAX_QUANTITY_PER_LINE) {
            throw new BusinessException("Số lượng tối đa là " + MAX_QUANTITY_PER_LINE + ".");
        }

        Branch branch = findBranch(branchId);
        if (!branch.isOpen()) {
            throw new  BusinessException(branch.getBranchName() + " hiện không nhận đơn.");
        }

        boolean cartHasItems = !cart.isEmpty();
        boolean cartHasOtherBranch = false;
        if (cart.getBranchId() != null) {
            cartHasOtherBranch = !cart.getBranchId().equals(branchId);
        }
        if (cartHasItems && cartHasOtherBranch) {
            throw new BusinessException("Giỏ hàng đang có món của " + cartBranchName(cart)
                    + ". Hãy thanh toán hoặc làm trống giỏ trước khi đặt tại " + branch.getBranchName() + ".");
        }

        checkItemIsSold(branch, type, refId);

        CartLine existing = cart.find(type, refId);
        if (existing != null) {
            int newQuantity = existing.getQuantity() + quantity;
            if (newQuantity > MAX_QUANTITY_PER_LINE) {
                throw new BusinessException("Mỗi món trong giỏ tối đa " + MAX_QUANTITY_PER_LINE
                        + " phần.");
            }
        }

        cart.setBranchId(branchId);
        cart.add(type, refId, quantity);
    }

    @Override
    public void switchBranch(Cart cart, Integer branchId) {
        requireCart(cart);
        Branch branch = findBranch(branchId);
        if (!branch.isOpen()) {
            throw new  BusinessException(branch.getBranchName() + " hiện không nhận đơn.");
        }
        //The customer confirmed on the page, so emptying the cart is expected here.
        cart.clear();
        cart.setBranchId(branchId);
    }

    @Override
    public void setQuantity(Cart cart, Integer branchId, CartLine.Type type, Integer refId, int quantity) {
        requireCart(cart);
        CartLine line = cart.find(type, refId);
        int current = line == null ? 0 : line.getQuantity();
        if (quantity > current) {
            add(cart, branchId, type, refId, quantity - current);
            return;
        }
        cart.update(type, refId, quantity);
        if (cart.isEmpty()) {
            cart.clear();
        }
    }

    @Override
    public List<String> findNotSoldAt(Cart cart, Integer branchId) {
        requireCart(cart);
        Branch branch = findBranch(branchId);
        List<String> names = new ArrayList<>();
        for (CartLine line : cart.getLines()) {
            if (!isSoldAt(branch, line)) {
                names.add(itemName(line));
            }
        }
        return names;
    }

    @Override
    public List<String> moveToBranch(Cart cart, Integer branchId) {
        List<String> removed = findNotSoldAt(cart, branchId);
        Branch branch = findBranch(branchId);
        if (!branch.isOpen()) {
            throw new BusinessException(branch.getBranchName() + " hiện không nhận đơn.");
        }
        cart.getLines().removeIf(line -> !isSoldAt(branch, line));
        cart.setBranchId(branchId);
        return removed;
    }

    private boolean isSoldAt(Branch branch, CartLine line) {
        try {
            checkItemIsSold(branch, line.getType(), line.getRefId());
            return true;
        } catch (BusinessException | NotFoundException ex) {
            return false;
        }
    }

    private String itemName(CartLine line) {
        if (line.getType() == CartLine.Type.DISH) {
            return dishRepository.findById(line.getRefId()).map(Dish::getDishName).orElse("Món không xác định");
        }
        return comboRepository.findById(line.getRefId()).map(Combo::getComboName).orElse("Combo không xác định");
    }

    @Override
    public CartView price(Cart cart, LocalDate day) {
        CartView view = new CartView();
        if (cart == null) {
            return view;
        }
        if (cart.isEmpty()) {
            return view;
        }
        if (cart.getBranchId() == null) {
            throw new BusinessException("Giỏ hàng chưa có chi nhánh. Vui lòng làm trống giỏ và thử lại.");
        }

        Branch branch = findBranch(cart.getBranchId());
        LocalDate pickupDay = day;
        if (pickupDay == null) {
            pickupDay = LocalDate.now();
        }
        view.setBranchId(branch.getBranchId());
        view.setBranchName(branch.getBranchName());

        for (CartLine line : cart.getLines()) {
            if (line.getType() == CartLine.Type.DISH) {
                view.getLines().add(priceDishLine(branch, line, pickupDay));
            } else {
                view.getLines().add(priceComboLine(branch, line, pickupDay));
            }
        }
        return view;
    }

    @Override
    public OrderType classify(CartView view) {
        if (view == null) {
            throw new BusinessException("Vui lòng chọn giỏ hàng.");
        }
        //Many items in total needs -> BULK: Manager approval and a deposit.
        if (view.getTotalQuantity() > appSettings.getNormalMaxItems()) {
            return OrderType.BULK;
        }
        //Many of one item -> BULK
        for (CartView.Line line : view.getLines()) {
            if (line.getQuantity() > appSettings.getNormalMaxPerItem()) {
                return OrderType.BULK;
            }
        }
        return OrderType.NORMAL;
    }

    private void requireCart(Cart cart) {
        if (cart == null) {
            throw new BusinessException("Không tải được giỏ hàng. Vui lòng tải lại trang.");
        }
    }

    private Branch findBranch(Integer branchId) {
        if (branchId == null) {
            throw new BusinessException("Vui lòng chọn chi nhánh.");
        }
        Branch branch = branchRepository.findById(branchId).orElse(null);
        if (branch == null) {
            throw new BusinessException("Không tìm thấy chi nhánh.");
        }
        return branch;
    }

    private String cartBranchName(Cart cart) {
        Branch cartBranch = branchRepository.findById(cart.getBranchId()).orElse(null);
        if (cartBranch == null) {
            return "chi nhánh khác";
        }
        return cartBranch.getBranchName();
    }

    private String findProblem(MenuEntryView entry, int quantity, LocalDate day) {
        if (!entry.isAvailable()) {
            return "Không bán ngày " + day + ".";
        }
        if (quantity > entry.getRemaining()) {
            return "Chỉ còn " + entry.getRemaining() + " phần cho ngày " + day + ".";
        }
        return null;
    }

    private CartView.Line missingLine(CartLine line, String message) {
        return new CartView.Line(line.getType(), line.getRefId(), "Món không xác định", null, message, line.getQuantity(), BigDecimal.ZERO, BigDecimal.ZERO, false);
    }

    private void checkItemIsSold(Branch branch, CartLine.Type type, Integer refId) {
        if (type == CartLine.Type.DISH) {
            Dish dish = dishRepository.findById(refId).orElse(null);
            if (dish == null) {
                throw new BusinessException("Không tìm thấy món.");
            }
            if (!branchMenuService.isSoldAndAvailable(branch, dish)) {
                throw new BusinessException(dish.getDishName() + " hiện không bán tại "
                        + branch.getBranchName() + ".");
            }
            return;
        }

        Combo combo = comboRepository.findById(refId).orElse(null);
        if (combo == null) {
            throw new NotFoundException("Không tìm thấy combo.");
        }
        if (!combo.getBranch().getBranchId().equals(branch.getBranchId())) {
            throw new BusinessException(combo.getComboName() + " không bán tại " + branch.getBranchName() + ".");
        }
        if (!combo.isActive()) {
            throw new BusinessException(combo.getComboName() + " đã ngừng bán.");
        }
        //Quota and the combo date range depend on the pickup day, so price() checks them later
    }

    private CartView.Line priceDishLine(Branch branch, CartLine line, LocalDate day) {
        Dish dish = dishRepository.findById(line.getRefId()).orElse(null);
        if (dish == null) {
            return missingLine(line, "Món này không còn tồn tại. Vui lòng xóa khỏi giỏ.");
        }

        MenuEntryView entry = branchMenuService.buildDishEntry(branch, dish, day);
        String problem = findProblem(entry, line.getQuantity(), day);

        String detail = entry.getCategoryName();
        boolean available = true;
        if (problem != null) {
            detail = problem;
            available = false;
        }
        return new CartView.Line(CartLine.Type.DISH, dish.getDishId(), dish.getDishName(), dish.getThumbnailUrl(), detail, line.getQuantity(), entry.getPrice(), entry.getPrice(), available);
    }

    private CartView.Line priceComboLine(Branch branch, CartLine line, LocalDate day) {
        Combo combo = comboRepository.findById(line.getRefId()).orElse(null);
        if (combo == null) {
            return missingLine(line, "Combo này không còn tồn tại. Vui lòng xóa khỏi giỏ.");
        }
        MenuEntryView entry = branchMenuService.buildComboEntry(branch, combo, day);
        String problem = findProblem(entry, line.getQuantity(), day);

        String detail = String.join(", ", entry.getIncludes());
        boolean available = true;
        if (problem != null) {
            detail = problem;
            available = false;
        }
        return new CartView.Line(CartLine.Type.COMBO, combo.getComboId(), combo.getComboName(), combo.getImageUrl(),
                detail, line.getQuantity(), entry.getPrice(), entry.getOriginalPrice(), available);
    }
}
