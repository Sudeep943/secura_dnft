package com.secura.dnft.controller;

import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import com.secura.dnft.request.response.GenericHeader;
import com.secura.dnft.security.JwtUserClaims;
import com.secura.dnft.security.JwtUtilServices;

import jakarta.servlet.http.HttpServletRequest;
@ControllerAdvice
public class JwtHeaderPopulationAdvice extends RequestBodyAdviceAdapter {

    private final JwtUtilServices jwtUtil;
    private final Map<Class<?>, Optional<Method[]>> methodCache = new ConcurrentHashMap<>();

    public JwtHeaderPopulationAdvice(JwtUtilServices jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean supports(
            MethodParameter methodParameter,
            Type targetType,
            Class<? extends HttpMessageConverter<?>> converterType
    ) {
        return true;

        //return HeaderAwareRequest.class.isAssignableFrom(methodParameter.getParameterType());
    }
    @Override
    public Object afterBodyRead(
            Object body,
            HttpInputMessage inputMessage,
            MethodParameter parameter,
            Type targetType,
            Class<? extends HttpMessageConverter<?>> converterType
    ) {
        if (body == null) {
            return null;
        }

        Optional<Method[]> methodsOpt = resolveHeaderMethods(body.getClass());
        if (methodsOpt.isEmpty()) {
            return body;
        }

        Method[] methods = methodsOpt.get();

        try {
            GenericHeader header = (GenericHeader) methods[0].invoke(body);
            if (header == null) {
                header = new GenericHeader();
            }

            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

            if (attributes != null) {
                HttpServletRequest httpRequest = attributes.getRequest();
                String authHeader = httpRequest.getHeader(HttpHeaders.AUTHORIZATION);

                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    String token = authHeader.substring(7);
                    JwtUserClaims claims = jwtUtil.extractAllUserClaims(token);

                    header.setUserId(claims.getUserId());
                    header.setApartmentId(claims.getApartmentId());
                    header.setRole(claims.getRole());
                    header.setPosition(claims.getPosition());
                    header.setFlatNo(claims.getFlatId());
                }
            }

            methods[1].invoke(body, header);
        } catch (Exception e) {
            throw new RuntimeException("Failed to populate GenericHeader from JWT", e);
        }

        return body;
    }

    private Optional<Method[]> resolveHeaderMethods(Class<?> clazz) {
        return methodCache.computeIfAbsent(clazz, c -> {
            try {
                Method getter = c.getMethod("getGenericHeader");
                Method setter = c.getMethod("setGenericHeader", GenericHeader.class);
                return Optional.of(new Method[]{getter, setter});
            } catch (NoSuchMethodException e) {
                return Optional.empty();
            }
        });
    }
}