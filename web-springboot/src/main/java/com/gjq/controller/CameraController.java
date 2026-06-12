package com.gjq.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gjq.common.Result;
import com.gjq.common.exception.BusinessException;
import com.gjq.entity.Camera;
import com.gjq.service.CameraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 摄像头设备控制器（不再使用 DTO，业务逻辑集中在 Controller）
 */
@Tag(name = "摄像头管理", description = "摄像头设备管理相关接口")
@RestController
@RequestMapping("/camera")
@RequiredArgsConstructor
public class CameraController {

    private final CameraService cameraService;

    /**
     * 创建摄像头设备
     */
    @Operation(summary = "创建摄像头", description = "创建新的摄像头设备")
    @PostMapping
    public Result<Long> createCamera(@RequestBody Camera camera) {
        if (camera == null || StrUtil.isBlank(camera.getName()) || StrUtil.isBlank(camera.getLocation())) {
            throw new BusinessException("设备名称和安装位置不能为空");
        }

        // 校验设备名称是否存在
        long count = cameraService.lambdaQuery()
                .eq(Camera::getName, camera.getName())
                .count();
        if (count > 0) {
            throw new BusinessException("设备名称已存在");
        }

        // 初始化状态为在线
        camera.setId(null);
        if (camera.getStatus() == null) {
            camera.setStatus(1);
        }

        cameraService.save(camera);
        return Result.success(camera.getId());
    }

    /**
     * 更新摄像头设备
     */
    @Operation(summary = "更新摄像头", description = "更新摄像头设备信息")
    @PutMapping
    public Result<Void> updateCamera(@RequestBody Camera camera) {
        if (camera == null || camera.getId() == null) {
            throw new BusinessException("设备ID不能为空");
        }

        Camera dbCamera = cameraService.getById(camera.getId());
        if (dbCamera == null) {
            throw new BusinessException("设备不存在");
        }

        // 校验设备名称是否存在
        if (StrUtil.isNotBlank(camera.getName())
                && !camera.getName().equals(dbCamera.getName())
                && cameraService.lambdaQuery().eq(Camera::getName, camera.getName()).count() > 0) {
            throw new BusinessException("设备名称已存在");
        }

        // 更新设备信息
        if (StrUtil.isNotBlank(camera.getName())) {
            dbCamera.setName(camera.getName());
        }
        if (StrUtil.isNotBlank(camera.getLocation())) {
            dbCamera.setLocation(camera.getLocation());
        }
        if (StrUtil.isNotBlank(camera.getIpAddress())) {
            dbCamera.setIpAddress(camera.getIpAddress());
        }
        if (StrUtil.isNotBlank(camera.getRtspUrl())) {
            dbCamera.setRtspUrl(camera.getRtspUrl());
        }
        if (camera.getStatus() != null) {
            dbCamera.setStatus(camera.getStatus());
        }
        if (camera.getFaultType() != null) {
            dbCamera.setFaultType(camera.getFaultType());
        }

        // 如果状态不是故障，清空故障类型
        if (dbCamera.getStatus() != null && dbCamera.getStatus() != 2) {
            dbCamera.setFaultType(null);
        }

        cameraService.updateById(dbCamera);
        return Result.success();
    }

    /**
     * 删除摄像头设备
     */
    @Operation(summary = "删除摄像头", description = "根据ID删除摄像头设备")
    @DeleteMapping("/{id}")
    public Result<Void> deleteCamera(@PathVariable Long id) {
        Camera camera = cameraService.getById(id);
        if (camera == null) {
            throw new BusinessException("设备不存在");
        }
        cameraService.removeById(id);
        return Result.success();
    }

    /**
     * 分页查询摄像头设备列表
     */
    @Operation(summary = "分页查询摄像头列表", description = "分页查询摄像头设备列表")
    @GetMapping("/page")
    public Result<IPage<Camera>> getCameraPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String ipAddress,
            @RequestParam(required = false) Integer status
    ) {
        LambdaQueryWrapper<Camera> wrapper = new LambdaQueryWrapper<Camera>()
                .like(StrUtil.isNotBlank(name), Camera::getName, name)
                .like(StrUtil.isNotBlank(location), Camera::getLocation, location)
                .like(StrUtil.isNotBlank(ipAddress), Camera::getIpAddress, ipAddress)
                .eq(status != null, Camera::getStatus, status);

        IPage<Camera> page = cameraService.page(new Page<>(current, size), wrapper);
        return Result.success(page);
    }

    /**
     * 获取摄像头设备详情
     */
    @Operation(summary = "获取摄像头详情", description = "根据ID获取摄像头设备详情")
    @GetMapping("/{id}")
    public Result<Camera> getCameraById(@PathVariable Long id) {
        Camera camera = cameraService.getById(id);
        if (camera == null) {
            throw new BusinessException("设备不存在");
        }
        return Result.success(camera);
    }

    /**
     * 更新摄像头设备状态
     */
    @Operation(summary = "更新摄像头状态", description = "更新摄像头设备的在线状态")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        if (body == null || !body.containsKey("status")) {
            throw new BusinessException("状态不能为空");
        }
        Integer status = body.get("status");

        Camera camera = cameraService.getById(id);
        if (camera == null) {
            throw new BusinessException("摄像头不存在");
        }

        camera.setStatus(status);
        // 状态调整后，如有需要也可以重置故障类型
        if (status != null && status != 2) {
            camera.setFaultType(null);
        }

        cameraService.updateById(camera);
        return Result.success();
    }
}
