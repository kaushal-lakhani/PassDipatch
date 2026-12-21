package com.example.PassDispatch.PassDispatch.exception;

import com.example.PassDispatch.PassDispatch.dto.BaseExceptionResponseDTO;
import com.example.PassDispatch.PassDispatch.util.RequestToolkit;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class Handler {

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<BaseExceptionResponseDTO> handleApplicationException(BaseException e, HttpServletRequest req){
        log.atError().setMessage(e.getDebugMessage()).addKeyValue("exceptionClass", e.getClass().getName()).log();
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

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseExceptionResponseDTO> handleGlobalException(BaseException e, HttpServletRequest req){
        log.atError().setMessage(e.getDebugMessage()).addKeyValue("exceptionClass", e.getClass().getName()).log();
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
