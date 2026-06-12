package com.gjq.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gjq.common.Result;
import com.gjq.common.exception.BusinessException;
import com.gjq.dto.fire.FireEventVO;
import com.gjq.entity.Camera;
import com.gjq.entity.FireEvent;
import com.gjq.entity.User;
import com.gjq.service.CameraService;
import com.gjq.service.FireEventService;
import com.gjq.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 火灾事件控制器（不再使用 DTO，业务逻辑集中在 Controller）
 */
@Slf4j
@Tag(name = "火灾事件", description = "火灾事件管理相关接口")
@RestController
@RequestMapping("/fire-event")
@RequiredArgsConstructor
public class FireEventController {

    private final FireEventService fireEventService;
    private final CameraService cameraService;
    private final UserService userService;

    @Value("${file.server.url}")
    private String fileServerUrl;

    /**
     * 创建火灾事件
     */
    @Operation(summary = "创建火灾事件", description = "创建新的火灾事件记录")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> createFireEvent(@RequestBody FireEvent fireEvent) {
        if (fireEvent == null || fireEvent.getCameraId() == null
                || fireEvent.getEventTime() == null
                || StrUtil.isBlank(fireEvent.getLocation())
                || fireEvent.getLevel() == null) {
            throw new BusinessException("摄像头、时间、位置和火情等级不能为空");
        }

        // 校验摄像头是否存在
        Camera camera = cameraService.getById(fireEvent.getCameraId());
        if (camera == null) {
            throw new BusinessException("摄像头不存在");
        }

        // 初始化事件
        fireEvent.setId(null);
        fireEvent.setStatus(0);

        // 保存事件
        fireEventService.save(fireEvent);

        // 发送火灾警报短信
        sendFireAlertSMS(camera, fireEvent);

        return Result.success(fireEvent.getId());
    }

    /**
     * 模拟发送火灾警报短信
     */
    private void sendFireAlertSMS(Camera camera, FireEvent fireEvent) {
        // 获取所有管理员用户
        List<User> admins = userService.list(new LambdaQueryWrapper<User>()
                .eq(User::getRole, 1)
                .eq(User::getStatus, 1));

        if (admins.isEmpty()) {
            log.warn("没有找到可通知的管理员用户");
            return;
        }

        // 格式化时间
        String eventTime = fireEvent.getEventTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        // 构建短信内容
        String smsContent = String.format(
                "【火灾预警】检测到火情！\n位置：%s\n时间：%s\n火情等级：%d级\n请及时处理！",
                camera.getLocation(),
                eventTime,
                fireEvent.getLevel()
        );

        // 模拟发送短信给每个管理员
        for (User admin : admins) {
            try {
                log.info("模拟发送短信到 {} ({}): {}",
                        admin.getRealName(),
                        admin.getPhone(),
                        smsContent);
            } catch (Exception e) {
                log.error("发送短信给管理员{}失败: {}", admin.getRealName(), e.getMessage());
            }
        }
    }

    /**
     * 处理火灾事件
     */
    @Operation(summary = "处理火灾事件", description = "处理火灾事件并记录处理结果")
    @PostMapping("/{id}/handle")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> handleFireEvent(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        if (body == null) {
            throw new BusinessException("请求体不能为空");
        }

        Object handlerIdObj = body.get("handlerId");
        Object handleResultObj = body.get("handleResult");
        if (handlerIdObj == null || handleResultObj == null) {
            throw new BusinessException("处理人ID和处理结果不能为空");
        }

        Long handlerId;
        try {
            handlerId = Long.valueOf(handlerIdObj.toString());
        } catch (NumberFormatException e) {
            throw new BusinessException("处理人ID格式不正确");
        }
        String handleResult = handleResultObj.toString().trim();
        if (handleResult.isEmpty()) {
            throw new BusinessException("处理结果不能为空");
        }

        // 查询事件
        FireEvent fireEvent = fireEventService.getById(id);
        if (fireEvent == null) {
            throw new BusinessException("事件不存在");
        }

        // 校验处理人是否存在
        User handler = userService.getById(handlerId);
        if (handler == null) {
            throw new BusinessException("处理人不存在");
        }

        // 更新事件信息
        fireEvent.setHandlerId(handlerId);
        fireEvent.setHandleTime(LocalDateTime.now());
        fireEvent.setHandleResult(handleResult);
        fireEvent.setStatus(2);
        fireEventService.updateById(fireEvent);
        return Result.success();
    }

    /**
     * 更新火灾事件
     */
    @Operation(summary = "更新火灾事件", description = "更新火灾事件信息")
    @PutMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateFireEvent(@PathVariable Long id, @RequestBody FireEvent fireEvent) {
        if (fireEvent == null) {
            throw new BusinessException("请求体不能为空");
        }

        // 查询事件
        FireEvent dbEvent = fireEventService.getById(id);
        if (dbEvent == null) {
            throw new BusinessException("事件不存在");
        }

        // 如果更新了摄像头，校验摄像头是否存在
        if (fireEvent.getCameraId() != null && !fireEvent.getCameraId().equals(dbEvent.getCameraId())) {
            Camera camera = cameraService.getById(fireEvent.getCameraId());
            if (camera == null) {
                throw new BusinessException("摄像头不存在");
            }
            dbEvent.setCameraId(fireEvent.getCameraId());
        }

        if (StrUtil.isNotBlank(fireEvent.getLocation())) {
            dbEvent.setLocation(fireEvent.getLocation());
        }
        if (fireEvent.getLevel() != null) {
            dbEvent.setLevel(fireEvent.getLevel());
        }
        if (StrUtil.isNotBlank(fireEvent.getImageUrl())) {
            dbEvent.setImageUrl(fireEvent.getImageUrl());
        }
        if (StrUtil.isNotBlank(fireEvent.getDescription())) {
            dbEvent.setDescription(fireEvent.getDescription());
        }

        fireEventService.updateById(dbEvent);
        return Result.success();
    }

    /**
     * 分页查询火灾事件列表
     */
    @Operation(summary = "分页查询火灾事件", description = "分页查询火灾事件列表")
    @GetMapping("/page")
    public Result<IPage<FireEventVO>> getFireEventPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long cameraId,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long handlerId,
            @RequestParam(required = false) LocalDateTime startTime,
            @RequestParam(required = false) LocalDateTime endTime
    ) {
        LambdaQueryWrapper<FireEvent> wrapper = new LambdaQueryWrapper<FireEvent>()
                .eq(cameraId != null, FireEvent::getCameraId, cameraId)
                .like(StrUtil.isNotBlank(location), FireEvent::getLocation, location)
                .eq(level != null, FireEvent::getLevel, level)
                .eq(status != null, FireEvent::getStatus, status)
                .eq(handlerId != null, FireEvent::getHandlerId, handlerId)
                .ge(startTime != null, FireEvent::getEventTime, startTime)
                .le(endTime != null, FireEvent::getEventTime, endTime)
                .orderByDesc(FireEvent::getEventTime);

        IPage<FireEvent> page = fireEventService.page(new Page<>(current, size), wrapper);
        IPage<FireEventVO> voPage = page.convert(this::convertToVO);
        return Result.success(voPage);
    }

    /**
     * 获取火灾事件详情
     */
    @Operation(summary = "获取火灾事件详情", description = "根据ID获取火灾事件详情")
    @GetMapping("/{id}")
    public Result<FireEventVO> getFireEventById(@PathVariable Long id) {
        FireEvent fireEvent = fireEventService.getById(id);
        if (fireEvent == null) {
            throw new BusinessException("事件不存在");
        }
        return Result.success(convertToVO(fireEvent));
    }

    /**
     * 更新火灾事件状态
     */
    @Operation(summary = "更新火灾事件状态", description = "更新火灾事件的处理状态")
    @PutMapping("/{id}/status")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateFireEventStatus(@PathVariable Long id, @RequestParam Integer status) {
        FireEvent fireEvent = fireEventService.getById(id);
        if (fireEvent == null) {
            throw new BusinessException("事件不存在");
        }
        fireEvent.setStatus(status);
        fireEventService.updateById(fireEvent);
        return Result.success();
    }

    /**
     * 删除火灾事件
     */
    @Operation(summary = "删除火灾事件", description = "根据ID删除火灾事件")
    @DeleteMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> deleteFireEvent(@PathVariable Long id) {
        FireEvent event = fireEventService.getById(id);
        if (event == null) {
            throw new BusinessException("火灾事件不存在");
        }

        // 如果有图片，删除图片文件
        deleteEventImage(event);

        fireEventService.removeById(id);
        return Result.success();
    }

    /**
     * 批量删除火灾事件
     */
    @Operation(summary = "批量删除火灾事件", description = "批量删除火灾事件")
    @DeleteMapping("/batch")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> batchDeleteFireEvents(@RequestBody List<Long> ids) {
        List<FireEvent> events = fireEventService.listByIds(ids);
        if (events.size() != ids.size()) {
            throw new BusinessException("部分火灾事件不存在");
        }

        RestTemplate restTemplate = new RestTemplate();
        for (FireEvent event : events) {
            deleteEventImage(event, restTemplate);
        }

        fireEventService.removeBatchByIds(ids);
        return Result.success();
    }

    /**
     * 将 FireEvent 转为 VO
     */
    private FireEventVO convertToVO(FireEvent fireEvent) {
        FireEventVO vo = BeanUtil.copyProperties(fireEvent, FireEventVO.class);

        // 设置摄像头名称
        Camera camera = cameraService.getById(fireEvent.getCameraId());
        if (camera != null) {
            vo.setCameraName(camera.getName());
        }

        // 设置处理人姓名
        if (fireEvent.getHandlerId() != null) {
            User handler = userService.getById(fireEvent.getHandlerId());
            if (handler != null) {
                vo.setHandlerName(handler.getRealName());
            }
        }

        return vo;
    }

    /**
     * 删除单条事件的图片
     */
    private void deleteEventImage(FireEvent event) {
        deleteEventImage(event, new RestTemplate());
    }

    /**
     * 使用给定 RestTemplate 删除事件图片
     */
    private void deleteEventImage(FireEvent event, RestTemplate restTemplate) {
        if (event.getImageUrl() == null || event.getImageUrl().isEmpty()) {
            return;
        }
        try {
            String imageUrl = event.getImageUrl();
            if (imageUrl.startsWith(fileServerUrl)) {
                String path = imageUrl.substring(fileServerUrl.length());
                String[] parts = path.split("/");
                if (parts.length >= 3) {
                    String bucket = parts[1];
                    String objectKey = parts[2];
                    restTemplate.delete(fileServerUrl + "/" + bucket + "/" + objectKey);
                }
            }
        } catch (Exception e) {
            log.error("删除火灾事件图片失败: {}", e.getMessage());
        }
    }
}
