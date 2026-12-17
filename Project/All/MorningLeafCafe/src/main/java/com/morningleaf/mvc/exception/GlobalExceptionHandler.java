package com.morningleaf.mvc.exception;

import com.morningleaf.mvc.config.GlobalModelAttributes;
import com.morningleaf.mvc.service.account.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** @ControllerAdvice: one place to turn exceptions into user-friendly pages. */
@ControllerAdvice
public class GlobalExceptionHandler {

    private final AuthService authService;
    private final GlobalModelAttributes globalModel;

    public GlobalExceptionHandler(AuthService authService, GlobalModelAttributes globalModel) {
        this.authService = authService;
        this.globalModel = globalModel;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.matches("/admin/dishes/[0-9]+/media/upload")) {
            RequestContextUtils.getOutputFlashMap(request).put("error", "Tệp vượt quá dung lượng cho phép.");
            return new ModelAndView("redirect:" + path.substring(0, path.length() - "/upload".length()));
        }
        return errorPage("Tệp quá lớn", "Tệp vượt quá dung lượng cho phép.", request);
    }

    /** Business rule error: go back to the previous page with the message. */
    @ExceptionHandler(BusinessException.class)
    public ModelAndView handleBusiness(BusinessException ex, HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            var flash = RequestContextUtils.getOutputFlashMap(request);
            flash.put("error", ex.getMessage());
            return new ModelAndView("redirect:" + referer);
        }
        return errorPage("Đã có lỗi xảy ra", ex.getMessage(), request);
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView handleNotFound(NotFoundException ex, HttpServletRequest request) {
        return errorPage("Không tìm thấy", ex.getMessage(), request);
    }

    /** A link to a page that does not exist: show our error page, not Spring's JSON / Whitelabel page. */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView handleNoPage(NoResourceFoundException ex, HttpServletRequest request) {
        return errorPage("Không tìm thấy trang", "Trang bạn tìm không tồn tại hoặc đã bị xóa.", request);
    }

    /** A wrong value in the address, e.g. /orders/abc or /menu?branchId=abc where a number is expected. */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ModelAndView handleBadAddress(Exception ex, HttpServletRequest request) {
        return errorPage("Đường dẫn không hợp lệ",
                "Đường dẫn bạn mở có giá trị không đúng. Vui lòng quay lại và thử lại.", request);
    }

    /**
     * The error page with the same header as other pages. @ModelAttribute methods do not run for
     * @ExceptionHandler views, so without this the header shows "Đăng nhập" even when signed in.
     */
    private ModelAndView errorPage(String title, String message, HttpServletRequest request) {
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", title);
        mv.addObject("message", message);
        mv.addObject("currentUser", currentUser());
        mv.addObject("cartCount", globalModel.cartCount(request.getSession()));
        mv.addObject("currentPath", globalModel.currentPath(request));
        return mv;
    }

    private Object currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authService.findByUsername(auth.getName()).orElse(null);
    }
}
