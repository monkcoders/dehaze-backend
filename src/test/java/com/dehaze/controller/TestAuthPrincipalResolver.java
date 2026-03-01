package com.dehaze.controller;

import com.dehaze.security.DehazeUserPrincipal;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.Collections;
import java.util.UUID;

/**
 * Test helper that resolves @AuthenticationPrincipal parameters in standalone MockMvc tests.
 */
class TestAuthPrincipalResolver implements HandlerMethodArgumentResolver {

    private final UUID userId;

    TestAuthPrincipalResolver(UUID userId) {
        this.userId = userId;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        return new DehazeUserPrincipal(
                userId, "test@example.com", "encoded",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }
}
