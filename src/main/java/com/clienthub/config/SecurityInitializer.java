package com.clienthub.config;

import jakarta.servlet.ServletContext;
import org.springframework.core.annotation.Order;
import org.springframework.security.web.context.AbstractSecurityWebApplicationInitializer;
import org.springframework.web.filter.CharacterEncodingFilter;

/** Registers the Spring Security filter chain in front of the DispatcherServlet. */
@Order(1)
public class SecurityInitializer extends AbstractSecurityWebApplicationInitializer {

    /** Tells Spring Security when a session ends, so that SessionService knows the open ones. */
    @Override
    protected boolean enableHttpSessionEventPublisher() {
        return true;
    }

    /** The encoding must be set before the security filter reads any form parameter. */
    @Override
    protected void beforeSpringSecurityFilterChain(ServletContext servletContext) {
        insertFilters(servletContext, new CharacterEncodingFilter("UTF-8", true));
    }
}
