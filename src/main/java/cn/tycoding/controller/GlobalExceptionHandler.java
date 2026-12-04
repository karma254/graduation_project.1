package cn.tycoding.controller;

import cn.tycoding.entity.Result;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

/**
 * 全局异常处理器
 * 统一处理所有异常，确保接口返回格式一致
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Preserve the HTTP status selected by controllers for authentication,
     * authorization and resource validation failures.
     */
    @ExceptionHandler(ResponseStatusException.class)
    @ResponseBody
    public ResponseEntity<Result> handleResponseStatusException(ResponseStatusException e) {
        Result result = new Result(false, e.getReason() == null ? e.getMessage() : e.getReason());
        result.setCode(e.getStatus().value());
        return ResponseEntity.status(e.getStatus()).body(result);
    }

    /**
     * 处理所有未捕获的异常
     */
    @ExceptionHandler(Exception.class)
    @ResponseBody
    public Result handleException(Exception e) {
        Result result = new Result();
        result.setCode(500);
        result.setMsg("服务器内部错误: " + e.getMessage());
        result.setSuccess(false);
        // 打印异常堆栈信息
        e.printStackTrace();
        return result;
    }

    /**
     * 处理参数异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseBody
    public Result handleIllegalArgumentException(IllegalArgumentException e) {
        Result result = new Result();
        result.setCode(400);
        result.setMsg("参数错误: " + e.getMessage());
        result.setSuccess(false);
        return result;
    }
}
