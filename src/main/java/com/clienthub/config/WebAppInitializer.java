package com.clienthub.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

/** Tomcat finds this class at startup. It replaces the servlet part of an old-style web.xml. */
public class WebAppInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    @Override
    public void onStartup(ServletContext servletContext) throws ServletException {
        super.onStartup(servletContext);
        // Every JSP builds links as ${ctx}/path, so the app also works under a context path
        servletContext.setAttribute("ctx", servletContext.getContextPath());
    }

    /** One application context holds everything, so transactions and @PreAuthorize work in all beans. */
    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class<?>[]{AppConfig.class, PersistenceConfig.class, SecurityConfig.class, WebConfig.class};
    }

    @Override
    protected Class<?>[] getServletConfigClasses() {
        return null;
    }

    @Override
    protected String[] getServletMappings() {
        return new String[]{"/"};
    }
}
