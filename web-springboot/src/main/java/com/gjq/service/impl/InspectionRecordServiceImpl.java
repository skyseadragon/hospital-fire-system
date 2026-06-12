package com.gjq.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gjq.entity.InspectionRecord;
import com.gjq.mapper.InspectionRecordMapper;
import com.gjq.service.InspectionRecordService;
import org.springframework.stereotype.Service;

/**
 * 消防检查记录服务实现类（仅提供通用 CRUD）
 */
@Service
public class InspectionRecordServiceImpl extends ServiceImpl<InspectionRecordMapper, InspectionRecord> implements InspectionRecordService {
}
