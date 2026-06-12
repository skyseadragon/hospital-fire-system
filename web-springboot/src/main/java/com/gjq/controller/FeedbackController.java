package com.gjq.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gjq.common.Result;
import com.gjq.common.exception.BusinessException;
import com.gjq.entity.Feedback;
import com.gjq.mapper.FeedbackMapper;
import com.gjq.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 用户反馈Controller（不再使用 DTO，业务逻辑集中在 Controller）
 */
@Tag(name = "用户反馈", description = "用户反馈管理相关接口")
@RestController
@RequestMapping("/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final FeedbackMapper feedbackMapper;

    /**
     * 分页查询用户反馈列表
     */
    @Operation(summary = "分页查询反馈", description = "分页查询用户反馈列表")
    @GetMapping("/page")
    public Result<IPage<Feedback>> getFeedbackPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) LocalDateTime startTime,
            @RequestParam(required = false) LocalDateTime endTime
    ) {
        Page<Feedback> page = new Page<>(current, size);
        IPage<Feedback> resultPage = feedbackMapper.selectFeedbackPage(
                page,
                null,
                userName,
                userId,
                type,
                status,
                startTime != null ? startTime.toString() : null,
                endTime != null ? endTime.toString() : null
        );
        return Result.success(resultPage);
    }

    /**
     * 获取用户反馈详情
     */
    @Operation(summary = "获取反馈详情", description = "根据ID获取用户反馈详情")
    @GetMapping("/{id}")
    public Result<Feedback> getFeedbackById(@Parameter(description = "反馈ID") @PathVariable Long id) {
        Page<Feedback> page = new Page<>(1, 1);
        IPage<Feedback> resultPage = feedbackMapper.selectFeedbackPage(
                page,
                id,
                null,
                null,
                null,
                null,
                null,
                null
        );
        Feedback feedback = resultPage.getRecords().stream().findFirst().orElse(null);
        if (feedback == null) {
            throw new BusinessException("反馈记录不存在");
        }
        return Result.success(feedback);
    }

    /**
     * 创建用户反馈
     */
    @Operation(summary = "创建反馈", description = "创建新的用户反馈")
    @PostMapping
    public Result<Void> createFeedback(@RequestBody Feedback feedback) {
        if (feedback == null || feedback.getUserId() == null || feedback.getType() == null) {
            throw new BusinessException("用户ID和反馈类型不能为空");
        }
        if (feedback.getContent() == null || feedback.getContent().trim().isEmpty()) {
            throw new BusinessException("反馈内容不能为空");
        }

        feedback.setId(null);
        feedback.setStatus(0);
        feedbackService.save(feedback);
        return Result.success();
    }

    /**
     * 回复用户反馈
     */
    @Operation(summary = "回复反馈", description = "管理员回复用户反馈")
    @PutMapping
    public Result<Void> replyFeedback(@RequestBody Map<String, Object> body) {
        if (body == null) {
            throw new BusinessException("请求体不能为空");
        }
        Object idObj = body.get("id");
        Object statusObj = body.get("status");
        Object replyObj = body.get("reply");

        if (idObj == null || statusObj == null) {
            throw new BusinessException("反馈ID和状态不能为空");
        }

        Long id;
        Integer status;
        try {
            id = Long.valueOf(idObj.toString());
            status = Integer.valueOf(statusObj.toString());
        } catch (NumberFormatException e) {
            throw new BusinessException("反馈ID或状态格式不正确");
        }

        Feedback feedback = feedbackService.getById(id);
        if (feedback == null) {
            throw new BusinessException("反馈记录不存在");
        }

        feedback.setStatus(status);
        if (replyObj != null) {
            feedback.setReply(replyObj.toString());
        }
        feedbackService.updateById(feedback);
        return Result.success();
    }

    /**
     * 删除用户反馈
     */
    @Operation(summary = "删除反馈", description = "根据ID删除用户反馈")
    @Parameter(name = "id", description = "反馈ID", required = true)
    @DeleteMapping("/{id}")
    public Result<Void> deleteFeedback(@PathVariable Long id) {
        if (!feedbackService.removeById(id)) {
            throw new BusinessException("删除反馈记录失败");
        }
        return Result.success();
    }
}
