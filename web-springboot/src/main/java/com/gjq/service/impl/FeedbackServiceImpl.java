package com.gjq.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gjq.entity.Feedback;
import com.gjq.mapper.FeedbackMapper;
import com.gjq.service.FeedbackService;
import org.springframework.stereotype.Service;

/**
 * 用户反馈Service实现类（仅提供通用 CRUD）
 */
@Service
public class FeedbackServiceImpl extends ServiceImpl<FeedbackMapper, Feedback> implements FeedbackService {
}
