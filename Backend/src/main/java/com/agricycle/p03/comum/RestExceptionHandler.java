package com.agricycle.p03.comum;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> api(ApiException exception, HttpServletRequest request) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ApiError(Instant.now(), exception.getStatus().value(), exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(MensagemValidacao::descrever)
                .orElse("Confira os campos do formulário antes de continuar.");
        return ResponseEntity.badRequest().body(new ApiError(Instant.now(), 400, message, request.getRequestURI()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException exception, HttpServletRequest request) {
        return ResponseEntity.badRequest()
                .body(new ApiError(Instant.now(), 400, "Não conseguimos ler os dados enviados. Confira os valores, as datas e as opções selecionadas antes de tentar novamente.", request.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
        String message = "Não foi possível usar essa seleção. Volte à lista e escolha uma das opções disponíveis.";
        return ResponseEntity.badRequest().body(new ApiError(Instant.now(), 400, message, request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> generic(Exception exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError(Instant.now(), 500, "Não conseguimos confirmar o resultado desta ação agora. Mantenha esta tela aberta e tente novamente para conferir o resultado. Se o problema continuar, informe ao responsável pelo sistema o que você estava tentando fazer.", request.getRequestURI()));
    }

    public record ApiError(Instant timestamp, int status, String message, String path) {
    }
}
