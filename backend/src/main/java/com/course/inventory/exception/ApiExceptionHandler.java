package com.course.inventory.exception;

import com.course.inventory.common.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiProblem.class)
    ResponseEntity<ApiResponse<Void>> business(ApiProblem problem) {
        return error(problem.status(), problem.error(), problem.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
        MethodArgumentTypeMismatchException.class, ServletRequestBindingException.class,
        ConstraintViolationException.class, HandlerMethodValidationException.class})
    ResponseEntity<ApiResponse<Void>> invalid(Exception exception) {
        return error(400, "VALIDATION_ERROR", "请求参数不合法");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<ApiResponse<Void>> duplicate(DuplicateKeyException exception) {
        return error(409, "DUPLICATE_KEY", "唯一字段已使用");
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiResponse<Void>> retry(PessimisticLockingFailureException exception) {
        return error(409, "CONCURRENT_RETRY", "数据库操作冲突，请重试");
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    ResponseEntity<ApiResponse<Void>> unavailable(RuntimeException exception) {
        return error(503, "DATABASE_UNAVAILABLE", "数据库暂不可用");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiResponse<Void>> database(DataAccessException exception) {
        return error(500, "INTERNAL_ERROR", "服务暂不可用");
    }

    @ExceptionHandler(RuntimeException.class)
    ResponseEntity<ApiResponse<Void>> unexpected(RuntimeException exception) {
        // 异常细节只用于内部定位，避免在日志中带入请求正文或 SQL 参数。
        org.slf4j.LoggerFactory.getLogger(ApiExceptionHandler.class)
            .error("Unhandled API error: {}", exception.getClass().getSimpleName());
        return error(500, "INTERNAL_ERROR", "服务暂不可用");
    }

    private static ResponseEntity<ApiResponse<Void>> error(int status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiResponse<>(status, message, code, null));
    }
}
