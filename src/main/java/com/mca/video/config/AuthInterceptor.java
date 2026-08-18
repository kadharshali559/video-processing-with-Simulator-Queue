package com.mca.video.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor that guards endpoints to ensure only authenticated users
 * can access regular pages, and only admins can access administration dashboard.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    
    private static final Logger logger = LoggerFactory.getLogger(AuthInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        String relativePath = path.substring(contextPath.length());

        // Restrict /app endpoints to logged-in users
        if (relativePath.startsWith("/app")) {
            if (session == null || session.getAttribute("userId") == null) {
                logger.warn("Unauthorized access attempt to resource '{}'. Redirecting to login.", relativePath);
                response.sendRedirect(contextPath + "/login");
                return false;
            }
        }
        
        // Restrict /admin endpoints to admins only
        if (relativePath.startsWith("/admin")) {
            if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
                logger.warn("Access denied for endpoint '{}'. Role ADMIN required.", relativePath);
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access Denied");
                return false;
            }
        }
        
        return true;
    }
}
