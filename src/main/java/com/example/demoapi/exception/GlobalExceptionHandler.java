package com.example.demoapi.exception;

import com.example.demoapi.common.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 处理自定义业务异常
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ResponseResult<Void>> handleRuntimeException(RuntimeException e) {
        log.error("业务异常: ", e);
        ResponseResult<Void> result = ResponseResult.error(400, e.getMessage());
        return ResponseEntity.badRequest().body(result);
    }

    /**
     * 处理ResponseStatusException异常
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ResponseResult<Void>> handleResponseStatusException(ResponseStatusException e) {
        log.error("响应状态异常: ", e);
        ResponseResult<Void> result = ResponseResult.error(e.getStatusCode().value(), e.getReason());
        return ResponseEntity.status(e.getStatusCode()).body(result);
    }

    /**
     * 处理其他未捕获的异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResponseResult<Void>> handleException(Exception e) {
        log.error("系统异常: ", e);
        ResponseResult<Void> result = ResponseResult.error(500, "系统内部错误");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
    }
}