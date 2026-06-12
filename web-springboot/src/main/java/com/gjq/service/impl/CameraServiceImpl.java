package com.gjq.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gjq.entity.Camera;
import com.gjq.mapper.CameraMapper;
import com.gjq.service.CameraService;
import org.springframework.stereotype.Service;

/**
 * 摄像头设备服务实现类（仅提供通用 CRUD）
 */
@Service
public class CameraServiceImpl extends ServiceImpl<CameraMapper, Camera> implements CameraService {
}
