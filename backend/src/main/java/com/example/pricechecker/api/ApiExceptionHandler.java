package com.example.pricechecker.api;

import com.example.pricechecker.account.AccountConflictException;
import com.example.pricechecker.account.InvalidAccountRequestException;
import com.example.pricechecker.product.CatalogProductConflictException;
import com.example.pricechecker.product.EbayApiException;
import com.example.pricechecker.product.SerpApiException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidFields(MethodArgumentNotValidException exception) {
        Map<String, String> fields = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage(),
                        (first, ignored) -> first));
        return new ApiError(Instant.now(), 400, "Bad Request", "Request validation failed.", fields);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidParameters(ConstraintViolationException exception) {
        return error(400, "Bad Request", "Request parameters are invalid.");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError unreadableRequest(Exception exception) {
        return error(400, "Bad Request", "The request contains invalid or missing values.");
    }

    @ExceptionHandler(InvalidAccountRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError invalidRequest(InvalidAccountRequestException exception) {
        return error(400, "Bad Request", exception.getMessage());
    }

    @ExceptionHandler(AccountConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError conflict(AccountConflictException exception) {
        return error(409, "Conflict", exception.getMessage());
    }

    @ExceptionHandler(CatalogProductConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError catalogConflict(CatalogProductConflictException exception) {
        return error(409, "Conflict", exception.getMessage());
    }

    @ExceptionHandler(BadCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiError badCredentials(BadCredentialsException exception) {
        return error(401, "Unauthorized", exception.getMessage());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError notFound(EntityNotFoundException exception) {
        return error(404, "Not Found", exception.getMessage());
    }

    @ExceptionHandler(RestClientException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ApiError retailerUnavailable(RestClientException exception) {
        return error(502, "Bad Gateway", "The retailer product service could not be reached.");
    }

    @ExceptionHandler(EbayApiException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ApiError invalidRetailerResponse(EbayApiException exception) {
        return error(502, "Bad Gateway", exception.getMessage());
    }

    @ExceptionHandler(SerpApiException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ApiError invalidAmazonResponse(SerpApiException exception) {
        return error(502, "Bad Gateway", exception.getMessage());
    }

    private static ApiError error(int status, String error, String message) {
        return new ApiError(Instant.now(), status, error, message, Map.of());
    }

    public record ApiError(Instant timestamp, int status, String error, String message,
                           Map<String, String> fieldErrors) {
    }
}
