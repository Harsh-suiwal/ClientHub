package com.clienthub.web;

import com.clienthub.common.NotFoundException;
import com.clienthub.common.RuleException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Turns every exception into a status code and a safe message. Details only go to the log. */
@ControllerAdvice
public class ErrorAdvice {

    private static final Logger log = LoggerFactory.getLogger(ErrorAdvice.class);

    @ExceptionHandler({NotFoundException.class, NoHandlerFoundException.class, NoResourceFoundException.class,
            MethodArgumentTypeMismatchException.class})
    public ModelAndView notFound(Exception e, HttpServletRequest request, HttpServletResponse response) {
        log.info("404 {}: {}", request.getRequestURI(), e.getMessage());
        return page(response, HttpStatus.NOT_FOUND, null);
    }

    @ExceptionHandler(RuleException.class)
    public ModelAndView rule(RuleException e, HttpServletRequest request, HttpServletResponse response) {
        log.info("409 {}: {}", request.getRequestURI(), e.getMessage());
        return page(response, HttpStatus.CONFLICT, e.getMessage());
    }

    /** Someone else changed the same record first: @Version, a lock or a unique constraint noticed it. */
    @ExceptionHandler({ConcurrencyFailureException.class, DataIntegrityViolationException.class})
    public ModelAndView conflict(Exception e, HttpServletRequest request, HttpServletResponse response) {
        log.warn("409 {}: {}", request.getRequestURI(), e.getMessage());
        return page(response, HttpStatus.CONFLICT,
                "Someone else changed this a moment before you. Go back, refresh the page and check it again.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView forbidden(HttpServletResponse response) {
        return page(response, HttpStatus.FORBIDDEN, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ModelAndView method(HttpServletResponse response) {
        return page(response, HttpStatus.METHOD_NOT_ALLOWED, null);
    }

    @ExceptionHandler(ServletRequestBindingException.class)
    public ModelAndView badRequest(HttpServletResponse response) {
        return page(response, HttpStatus.BAD_REQUEST, "Something was missing from that request. Please try again.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView unexpected(Exception e, HttpServletRequest request, HttpServletResponse response) {
        log.error("500 {}", request.getRequestURI(), e);
        return page(response, HttpStatus.INTERNAL_SERVER_ERROR, null);
    }

    private static ModelAndView page(HttpServletResponse response, HttpStatus status, String message) {
        response.setStatus(status.value());
        ModelAndView page = new ModelAndView("error");
        page.addObject("status", status.value());
        page.addObject("message", message);
        return page;
    }
}
