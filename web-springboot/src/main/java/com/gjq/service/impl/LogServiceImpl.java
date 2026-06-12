package com.gjq.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gjq.common.exception.BusinessException;
import com.gjq.entity.Log;
import com.gjq.mapper.LogMapper;
import com.gjq.service.LogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 系统日志Service实现类
 */
@Service
public class LogServiceImpl extends ServiceImpl<LogMapper, Log> implements LogService {

    @Override
    public IPage<Log> getLogPage(long current, long size,
                                 Long userId, Integer type, Integer status,
                                 String startTime, String endTime) {
        Page<Log> page = new Page<>(current, size);
        return baseMapper.selectLogPage(
                page,
                null,
                userId,
                type,
                status,
                startTime,
                endTime
        );
    }

    @Override
    public Log getLogById(Long id) {
        Page<Log> page = new Page<>(1, 1);
        IPage<Log> logPage = baseMapper.selectLogPage(
                page,
                id,
                null,
                null,
                null,
                null,
                null
        );

        Log log = logPage.getRecords().isEmpty() ? null : logPage.getRecords().get(0);

        if (log == null) {
            throw new BusinessException("日志不存在");
        }

        return log;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLog(Long id) {
        if (!removeById(id)) {
            throw new BusinessException("删除日志失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearLog() {
        baseMapper.clearLog();
    }

    /**
     * 根据IP获取位置信息
     */
    private String getLocationByIp(String ip) {
        if (ip == null || ip.isEmpty()) {
            return "未知位置";
        }

        if ("127.0.0.1".equals(ip) || "localhost".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
            return "本地";
        }

        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
            return "内网";
        }

        return "外网";
    }

    /**
     * 填充日志基本信息
     */
    private void fillLogInfo(Log log, Long userId, Integer type, String module, String description,
                            String method, String params, String ip, Integer status, String error) {
        log.setUserId(userId != null ? userId : 0L);
        log.setType(type);
        log.setModule(module != null ? module : "未知模块");
        log.setDescription(description != null ? description : "未知操作");
        log.setMethod(method != null ? method : "");
        log.setParams(params);
        log.setIp(ip != null ? ip : "");
        log.setLocation(getLocationByIp(ip));
        log.setStatus(status != null ? status : 0);
        log.setError(error);

        if (userId != null && userId > 0) {
            try {
                String userName = baseMapper.selectUsernameById(userId);
                if (userName != null) {
                    log.setUserName(userName);
                }
            } catch (Exception e) {
                // 如果查询失败，不影响日志记录的其他部分
                System.out.println("获取用户名失败: " + e.getMessage());
            }
        }
    }

    @Override
    public void recordLoginLog(Long userId, Integer status, String ip, String error) {
        Log log = new Log();
        fillLogInfo(log, userId, 1, "用户登录",
                status != null && status == 1 ? "登录成功" : "登录失败",
                "POST", null, ip, status, error);
        save(log);
    }

    @Override
    public void recordOperationLog(Long userId, String module, String description, String method, String params, String ip) {
        Log log = new Log();
        fillLogInfo(log, userId, 2, module, description, method, params, ip, 1, null);
        save(log);
    }

    @Override
    public void recordErrorLog(Long userId, String module, String description, String method, String params, String ip, String error) {
        Log log = new Log();
        fillLogInfo(log, userId, 3, module, description, method, params, ip, 0, error);
        save(log);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateLogStatus(Long id, Integer status, String error) {
        // 先查询日志是否存在
        Log log = getById(id);
        if (log == null) {
            throw new BusinessException("日志不存在");
        }

        // 更新状态
        log.setStatus(status);

        // 如果状态为失败且提供了错误信息，更新错误信息
        if (status != null && status == 0 && error != null) {
            log.setError(error);
        }

        // 如果状态为成功，清空错误信息
        if (status != null && status == 1) {
            log.setError(null);
        }

        // 更新描述，反映状态变更
        if (log.getType() == 1) { // 登录日志
            log.setDescription(log.getStatus() == 1 ? "登录成功" : "登录失败");
        }

        // 保存更新
        if (!updateById(log)) {
            throw new BusinessException("更新日志状态失败");
        }
    }
}
