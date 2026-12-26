package com.wzut.iiot.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 【答辩核心文件 6】全局异常处理器（@RestControllerAdvice）
 *
 * 通俗理解：这是整个后端的“安全气囊 / 统一兜底拦截器”。
 * 不管 Controller、Service 还是数据库 SQL 抛出什么异常，都会自动汇总到这里，
 * 转成统一的 JSON 格式 {code, message, data: null} 返回给前端，
 * 绝对不会把一长串 Java 异常堆栈暴露给用户（严格满足任务书安全与工程规范要求）。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 1. 业务与权限异常（如非法状态跳转 400、防水平越权 403、资源不存在 404、重复提交 409） */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(Result.fail(ex.getStatus().value(), ex.getMessage()));
    }

    /** 2. 后端 @Valid + Bean Validation 参数校验失败（如注册密码少于 6 位或不含字母）-> 返回 400 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(400, msg.isEmpty() ? "请求参数校验失败" : msg));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraint(ConstraintViolationException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(400, "参数不合法：" + ex.getMessage()));
    }

    /** 3. 前端传来的 JSON 格式损坏无法反序列化 -> 返回 400 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Result.fail(400, "请求体 JSON 格式错误"));
    }

    /** 4. 认证失败 -> 返回 401 */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Result<Void>> handleAuth(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Result.fail(401, "未登录或登录凭证已失效，请重新登录"));
    }

    /** 5. Spring Security @PreAuthorize 鉴权失败 -> 返回 403 */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result<Void>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Result.fail(403, "权限不足，禁止访问该接口"));
    }

    /**
     * 6. 数据库约束冲突（唯一索引 UNIQUE 冲突，或外键 FOREIGN KEY 限制：如设备下还有工单时尝试删除设备）
     * -> 返回友好中文提示 409，而不把底层 SQLite 报错暴露给前端
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("数据库完整性约束冲突: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.fail(409, "数据冲突或存在关联记录，无法执行当前操作"));
    }

    /** 7. 最终兜底：捕获所有未预料的系统异常，只在后端日志打印堆栈，前端只返回通用 500 提示 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnexpected(Exception ex) {
        log.error("系统内部未捕获异常", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(500, "服务器内部错误，请稍后重试"));
    }
}
