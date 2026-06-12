package com.gjq.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.gjq.common.Result;
import com.gjq.common.exception.BusinessException;
import com.gjq.entity.Log;
import com.gjq.entity.User;
import com.gjq.service.LogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 系统日志Controller（不再使用 DTO，业务逻辑集中在 Controller）
 */
@Tag(name = "系统日志管理", description = "系统日志相关接口")
@RestController
@RequestMapping("/log")
@RequiredArgsConstructor
public class LogController {

    private final LogService logService;
    private final HttpSession session;

    /**
     * 分页查询系统日志列表
     */
    @Operation(summary = "分页查询系统日志列表", description = "根据查询条件分页获取系统日志列表")
    @Parameters({
        @Parameter(name = "current", description = "当前页码", required = true),
        @Parameter(name = "size", description = "每页数量", required = true),
        @Parameter(name = "userId", description = "用户ID"),
        @Parameter(name = "type", description = "日志类型：1-登录日志，2-操作日志，3-异常日志"),
        @Parameter(name = "status", description = "操作状态：0-失败，1-成功"),
        @Parameter(name = "startTime", description = "开始时间，字符串形式"),
        @Parameter(name = "endTime", description = "结束时间，字符串形式")
    })
    @GetMapping("/page")
    public Result<IPage<Log>> getLogPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime
    ) {
        return Result.success(logService.getLogPage(current, size, userId, type, status, startTime, endTime));
    }

    /**
     * 获取系统日志详情
     */
    @Operation(summary = "获取系统日志详情", description = "根据ID获取系统日志详细信息")
    @Parameter(name = "id", description = "日志ID", required = true)
    @GetMapping("/{id}")
    public Result<Log> getLogById(@PathVariable Long id) {
        return Result.success(logService.getLogById(id));
    }

    /**
     * 删除系统日志
     */
    @Operation(summary = "删除系统日志", description = "根据ID删除指定的系统日志")
    @Parameter(name = "id", description = "日志ID", required = true)
    @DeleteMapping("/{id}")
    public Result<Void> deleteLog(@PathVariable Long id) {
        logService.deleteLog(id);
        return Result.success();
    }

    /**
     * 清空系统日志
     */
    @Operation(summary = "清空系统日志", description = "清空所有系统日志")
    @DeleteMapping("/clear")
    public Result<Void> clearLog() {
        logService.clearLog();
        return Result.success();
    }

    /**
     * 创建系统日志
     */
    @Operation(summary = "创建系统日志", description = "创建新的系统日志记录")
    @PostMapping
    public Result<Void> createLog(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        if (body == null) {
            throw new BusinessException("请求体不能为空");
        }

        // 获取请求IP，考虑代理情况
        String ip = getClientIp(request);

        // 获取用户ID - 优先从请求体中获取，如果没有则尝试从会话获取
        Long userId = 0L;
        Object userIdObj = body.get("userId");
        if (userIdObj != null) {
            try {
                userId = Long.valueOf(userIdObj.toString());
            } catch (NumberFormatException e) {
                throw new BusinessException("用户ID格式不正确");
            }
        } else {
            Object sessionUser = session.getAttribute("user");
            if (sessionUser instanceof User) {
                User currentUser = (User) sessionUser;
                if (currentUser.getId() != null) {
                    userId = currentUser.getId();
                }
            }
        }

        // 必要字段
        Object typeObj = body.get("type");
        Object moduleObj = body.get("module");
        Object descriptionObj = body.get("description");
        Object methodObj = body.get("method");
        Object statusObj = body.get("status");

        if (typeObj == null) {
            throw new BusinessException("日志类型不能为空");
        }
        if (statusObj == null) {
            throw new BusinessException("操作状态不能为空");
        }

        Integer type;
        Integer status;
        try {
            type = Integer.valueOf(typeObj.toString());
            status = Integer.valueOf(statusObj.toString());
        } catch (NumberFormatException e) {
            throw new BusinessException("日志类型或状态格式不正确");
        }

        String module = moduleObj != null && !moduleObj.toString().trim().isEmpty() ? moduleObj.toString().trim() : "未知模块";
        String description = descriptionObj != null && !descriptionObj.toString().trim().isEmpty() ? descriptionObj.toString().trim() : "未知操作";
        String method = methodObj != null && !methodObj.toString().trim().isEmpty() ? methodObj.toString().trim() : request.getMethod();
        String params = body.get("params") != null ? body.get("params").toString() : null;
        String error = body.get("error") != null ? body.get("error").toString() : null;

        // 根据日志类型决定调用哪个方法
        if (type == 1) {
            // 登录日志
            logService.recordLoginLog(userId, status, ip, error);
        } else if (type == 2) {
            // 操作日志
            logService.recordOperationLog(
                    userId,
                    module,
                    description,
                    method,
                    params,
                    ip
            );
        } else if (type == 3) {
            // 异常日志
            logService.recordErrorLog(
                    userId,
                    module,
                    description,
                    method,
                    params,
                    ip,
                    error
            );
        }

        return Result.success();
    }

    /**
     * 获取客户端真实IP地址
     *
     * @param request HTTP请求
     * @return 客户端IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");

        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }

        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }

        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }

        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }

        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // 多个代理的情况，第一个IP为客户端真实IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip;
    }

    /**
     * 更新日志状态
     */
    @Operation(summary = "更新日志状态", description = "更新指定日志的状态")
    @PutMapping("/status")
    public Result<Void> updateLogStatus(@RequestBody Map<String, Object> body) {
        if (body == null) {
            throw new BusinessException("请求体不能为空");
        }
        Object idObj = body.get("id");
        Object statusObj = body.get("status");
        Object errorObj = body.get("error");

        if (idObj == null || statusObj == null) {
            throw new BusinessException("日志ID和状态不能为空");
        }

        Long id;
        Integer status;
        try {
            id = Long.valueOf(idObj.toString());
            status = Integer.valueOf(statusObj.toString());
        } catch (NumberFormatException e) {
            throw new BusinessException("日志ID或状态格式不正确");
        }

        String error = errorObj != null ? errorObj.toString() : null;
        logService.updateLogStatus(id, status, error);
        return Result.success();
    }
}
