package com.morningleaf.mvc.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** @ControllerAdvice: one place to turn exceptions into user-friendly pages. */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.matches("/admin/dishes/[0-9]+/media/upload")) {
            RequestContextUtils.getOutputFlashMap(request).put("error", "File exceeds the upload size limit.");
            return new ModelAndView("redirect:" + path.substring(0, path.length() - "/upload".length()));
        }
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", "Upload too large");
        mv.addObject("message", "File exceeds the upload size limit.");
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
        mv.addObject("title", "Something went wrong");
        mv.addObject("message", ex.getMessage());
        return mv;
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView handleNotFound(NotFoundException ex) {
        ModelAndView mv = new ModelAndView("error/error");
        mv.addObject("title", "Not found");
        mv.addObject("message", ex.getMessage());
        return mv;
    }
}
