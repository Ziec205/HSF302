package com.morningleaf.mvc.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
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

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.matches("/admin/dishes/[0-9]+/media/upload")) {
            RequestContextUtils.getOutputFlashMap(request).put("error", "Tệp vượt quá dung lượng cho phép.");
            return new ModelAndView("redirect:" + path.substring(0, path.length() - "/upload".length()));
        }
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", "Tệp quá lớn");
        mv.addObject("message", "Tệp vượt quá dung lượng cho phép.");
        return mv;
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
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", "Đã có lỗi xảy ra");
        mv.addObject("message", ex.getMessage());
        return mv;
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView handleNotFound(NotFoundException ex) {
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", "Không tìm thấy");
        mv.addObject("message", ex.getMessage());
        return mv;
    }

    /** A link to a page that does not exist: show our error page, not Spring's JSON / Whitelabel page. */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView handleNoPage(NoResourceFoundException ex) {
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", "Không tìm thấy trang");
        mv.addObject("message", "Trang bạn tìm không tồn tại hoặc đã bị xóa.");
        return mv;
    }

    /** A wrong value in the address, e.g. /orders/abc or /menu?branchId=abc where a number is expected. */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ModelAndView handleBadAddress(Exception ex) {
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", "Đường dẫn không hợp lệ");
        mv.addObject("message", "Đường dẫn bạn mở có giá trị không đúng. Vui lòng quay lại và thử lại.");
        return mv;
    }
}
