package com.gjq.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gjq.entity.User;
import com.gjq.mapper.UserMapper;
import com.gjq.service.UserService;
import org.springframework.stereotype.Service;

/**
 * 用户服务实现类（仅提供 MyBatis-Plus 通用 CRUD）
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
}
