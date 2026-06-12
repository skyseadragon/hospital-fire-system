package com.gjq.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gjq.common.Result;
import com.gjq.common.exception.BusinessException;
import com.gjq.dto.inspection.InspectionRecordVO;
import com.gjq.entity.InspectionRecord;
import com.gjq.entity.User;
import com.gjq.service.InspectionRecordService;
import com.gjq.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 消防检查记录控制器（不再使用 DTO，业务逻辑集中在 Controller）
 */
@Tag(name = "消防检查", description = "消防检查记录管理相关接口")
@RestController
@RequestMapping("/inspection-record")
@RequiredArgsConstructor
public class InspectionRecordController {

    private final InspectionRecordService inspectionRecordService;
    private final UserService userService;

    /**
     * 创建消防检查记录
     */
    @Operation(summary = "创建检查记录", description = "创建新的消防检查记录")
    @PostMapping
    public Result<Long> createInspectionRecord(@RequestBody InspectionRecord record) {
        if (record == null || record.getInspectorId() == null
                || record.getInspectionTime() == null
                || StrUtil.isBlank(record.getLocation())) {
            throw new BusinessException("检查人、检查时间和检查位置不能为空");
        }

        User inspector = userService.getById(record.getInspectorId());
        if (inspector == null) {
            throw new BusinessException("检查人不存在");
        }

        record.setId(null);
        inspectionRecordService.save(record);
        return Result.success(record.getId());
    }

    /**
     * 更新消防检查记录
     */
    @Operation(summary = "更新检查记录", description = "更新已有的消防检查记录")
    @PutMapping
    public Result<Void> updateInspectionRecord(@RequestBody InspectionRecord record) {
        if (record == null || record.getId() == null) {
            throw new BusinessException("记录ID不能为空");
        }

        InspectionRecord dbRecord = inspectionRecordService.getById(record.getId());
        if (dbRecord == null) {
            throw new BusinessException("记录不存在");
        }

        if (record.getInspectorId() != null && !record.getInspectorId().equals(dbRecord.getInspectorId())) {
            User inspector = userService.getById(record.getInspectorId());
            if (inspector == null) {
                throw new BusinessException("检查人不存在");
            }
            dbRecord.setInspectorId(record.getInspectorId());
        }
        if (record.getInspectionTime() != null) {
            dbRecord.setInspectionTime(record.getInspectionTime());
        }
        if (StrUtil.isNotBlank(record.getLocation())) {
            dbRecord.setLocation(record.getLocation());
        }
        if (StrUtil.isNotBlank(record.getResult())) {
            dbRecord.setResult(record.getResult());
        }
        if (record.getStatus() != null) {
            dbRecord.setStatus(record.getStatus());
        }
        if (StrUtil.isNotBlank(record.getImageUrls())) {
            dbRecord.setImageUrls(record.getImageUrls());
        }

        inspectionRecordService.updateById(dbRecord);
        return Result.success();
    }

    /**
     * 删除消防检查记录
     */
    @Operation(summary = "删除检查记录", description = "根据ID删除消防检查记录")
    @DeleteMapping("/{id}")
    public Result<Void> deleteInspectionRecord(@Parameter(description = "记录ID") @PathVariable Long id) {
        InspectionRecord record = inspectionRecordService.getById(id);
        if (record == null) {
            throw new BusinessException("记录不存在");
        }
        inspectionRecordService.removeById(id);
        return Result.success();
    }

    /**
     * 分页查询消防检查记录列表
     */
    @Operation(summary = "分页查询检查记录", description = "分页查询消防检查记录列表")
    @GetMapping("/page")
    public Result<IPage<InspectionRecordVO>> getInspectionRecordPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long inspectorId,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) LocalDateTime startTime,
            @RequestParam(required = false) LocalDateTime endTime
    ) {
        LambdaQueryWrapper<InspectionRecord> wrapper = new LambdaQueryWrapper<InspectionRecord>()
                .eq(inspectorId != null, InspectionRecord::getInspectorId, inspectorId)
                .like(StrUtil.isNotBlank(location), InspectionRecord::getLocation, location)
                .eq(status != null, InspectionRecord::getStatus, status)
                .ge(startTime != null, InspectionRecord::getInspectionTime, startTime)
                .le(endTime != null, InspectionRecord::getInspectionTime, endTime)
                .orderByDesc(InspectionRecord::getInspectionTime);

        IPage<InspectionRecord> page = inspectionRecordService.page(new Page<>(current, size), wrapper);
        IPage<InspectionRecordVO> voPage = page.convert(this::convertToVO);
        return Result.success(voPage);
    }

    /**
     * 获取消防检查记录详情
     */
    @Operation(summary = "获取检查记录详情", description = "根据ID获取消防检查记录详情")
    @GetMapping("/{id}")
    public Result<InspectionRecordVO> getInspectionRecordById(@Parameter(description = "记录ID") @PathVariable Long id) {
        InspectionRecord record = inspectionRecordService.getById(id);
        if (record == null) {
            throw new BusinessException("记录不存在");
        }
        return Result.success(convertToVO(record));
    }

    /**
     * 转换为VO对象
     */
    private InspectionRecordVO convertToVO(InspectionRecord record) {
        InspectionRecordVO vo = BeanUtil.copyProperties(record, InspectionRecordVO.class);

        User inspector = userService.getById(record.getInspectorId());
        if (inspector != null) {
            vo.setInspectorName(inspector.getRealName());
        }

        return vo;
    }
}
