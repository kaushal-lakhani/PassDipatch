package com.example.PassDispatch.PassDispatch.security;

import com.example.PassDispatch.PassDispatch.dto.BaseExceptionResponseDTO;
import com.example.PassDispatch.PassDispatch.util.RequestToolkit;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Unified JSON error responder for Spring Security authentication (401) and authorization (403) failures.
 */
@Slf4j
public class SecurityErrorResponder implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public SecurityErrorResponder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        String message = resolveAuthMessage(authException);
        log.atWarn()
                .setMessage("Authentication failed at {} {}: {}")
                .addArgument(request.getMethod())
                .addArgument(request.getRequestURI())
                .addArgument(authException.getMessage())
                .log();
        writeError(request, response, HttpStatus.UNAUTHORIZED, message);
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        log.atWarn()
                .setMessage("Access denied at {} {}: {}")
                .addArgument(request.getMethod())
                .addArgument(request.getRequestURI())
                .addArgument(accessDeniedException.getMessage())
                .log();
        writeError(request, response, HttpStatus.FORBIDDEN, "Access denied");
    }

    private String resolveAuthMessage(AuthenticationException authException) {
        if (authException instanceof InvalidBearerTokenException) {
            return "Invalid or expired bearer token";
        }
        if (authException instanceof InsufficientAuthenticationException) {
            return "Authentication required";
        }
        String msg = authException.getMessage();
        return (msg != null && !msg.isBlank()) ? msg : "Authentication required";
    }

    private void writeError(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String message
    ) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        BaseExceptionResponseDTO body = BaseExceptionResponseDTO.builder()
                .status(status.value())
                .message(message)
                .path(request.getRequestURI())
                .refId(RequestToolkit.getRefId(request))
                .build();

        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
