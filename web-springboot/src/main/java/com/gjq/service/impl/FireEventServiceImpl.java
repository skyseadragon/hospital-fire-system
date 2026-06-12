package com.gjq.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gjq.entity.FireEvent;
import com.gjq.mapper.FireEventMapper;
import com.gjq.service.FireEventService;
import org.springframework.stereotype.Service;

/**
 * 火灾事件服务实现类（仅提供通用 CRUD）
 */
@Service
public class FireEventServiceImpl extends ServiceImpl<FireEventMapper, FireEvent> implements FireEventService {
}
