package com.example.PassDispatch.PassDispatch.exception;

import com.example.PassDispatch.PassDispatch.dto.BaseExceptionResponseDTO;
import com.example.PassDispatch.PassDispatch.dto.ValidationExceptionResponseDTO;
import com.example.PassDispatch.PassDispatch.util.RequestToolkit;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class Handler {

        @ExceptionHandler(BaseException.class)
        public ResponseEntity<BaseExceptionResponseDTO> handleApplicationException(BaseException e,
                        HttpServletRequest req) {
                log.atError().setMessage(e.getDebugMessage()).addKeyValue("exceptionClass", e.getClass().getName())
                                .log();
                BaseExceptionResponseDTO response = BaseExceptionResponseDTO.builder()
                                .status(e.getStatus().value())
                                .message(e.getMessage())
                                .path(req.getRequestURI())
                                .refId(RequestToolkit.getRefId(req))
                                .build();

                return ResponseEntity
                                .status(e.getStatus())
                                .body(response);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ValidationExceptionResponseDTO> handleValidationException(
                        MethodArgumentNotValidException ex,
                        HttpServletRequest req) {
                Map<String, String> fieldErrors = new LinkedHashMap<>();
                for (FieldError error : ex.getBindingResult().getFieldErrors()) {
                        fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
                }

                log.atWarn().setMessage("Validation failed at {} with {} field error(s)")
                                .addArgument(req.getRequestURI())
                                .addArgument(fieldErrors.size())
                                .log();

                ValidationExceptionResponseDTO response = new ValidationExceptionResponseDTO(
                                HttpStatus.BAD_REQUEST.value(),
                                "Validation failed",
                                RequestToolkit.getRefId(req),
                                req.getRequestURI(),
                                fieldErrors);

                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ValidationExceptionResponseDTO> handleUnreadablePayload(
                        HttpMessageNotReadableException ex,
                        HttpServletRequest req) {
                log.atWarn().setMessage("Malformed JSON or invalid enum value at {}: {}")
                                .addArgument(req.getRequestURI())
                                .addArgument(ex.getMessage())
                                .log();

                ValidationExceptionResponseDTO response = new ValidationExceptionResponseDTO(
                                HttpStatus.BAD_REQUEST.value(),
                                "Malformed request body or invalid enum value",
                                RequestToolkit.getRefId(req),
                                req.getRequestURI(),
                                Map.of("body", "Invalid JSON syntax or unsupported enum value"));

                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<BaseExceptionResponseDTO> handleGlobalException(Exception e, HttpServletRequest req) {
                log.atError()
                                .setMessage("Unhandled exception at {}: {}")
                                .addArgument(req.getRequestURI())
                                .addArgument(e.getMessage())
                                .addKeyValue("exceptionClass", e.getClass().getName())
                                .setCause(e)
                                .log();
                BaseExceptionResponseDTO response = BaseExceptionResponseDTO.builder()
                                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                                .message("Something went wrong!")
                                .path(req.getRequestURI())
                                .refId(RequestToolkit.getRefId(req))
                                .build();

                return ResponseEntity
                                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(response);
        }
}
