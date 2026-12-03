package com.assetsphere.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalErrors {

    @ExceptionHandler(AccessDeniedException.class)
    public String forbidden(AccessDeniedException ex, Model model, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("error", "Forbidden");
        return "error";
    }

    @ExceptionHandler(Exception.class)
    public String error(Exception ex, Model model, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        model.addAttribute("error", ex.getMessage() == null ? "The request could not be completed" : ex.getMessage());
        return "error";
    }
}
