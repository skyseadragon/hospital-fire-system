package com.gjq.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.gjq.entity.Log;

/**
 * 系统日志Service接口
 */
public interface LogService extends IService<Log> {

    /**
     * 分页查询系统日志列表
     *
     * @param current   当前页码
     * @param size      每页数量
     * @param userId    用户ID
     * @param type      日志类型：1-登录日志，2-操作日志，3-异常日志
     * @param status    操作状态：0-失败，1-成功
     * @param startTime 开始时间字符串
     * @param endTime   结束时间字符串
     * @return 分页结果
     */
    IPage<Log> getLogPage(long current, long size,
                          Long userId, Integer type, Integer status,
                          String startTime, String endTime);

    /**
     * 获取系统日志详情
     *
     * @param id 日志ID
     * @return 日志详情
     */
    Log getLogById(Long id);

    /**
     * 删除系统日志
     *
     * @param id 日志ID
     */
    void deleteLog(Long id);

    /**
     * 清空系统日志
     */
    void clearLog();

    /**
     * 记录登录日志
     */
    void recordLoginLog(Long userId, Integer status, String ip, String error);

    /**
     * 记录操作日志
     */
    void recordOperationLog(Long userId, String module, String description,
                            String method, String params, String ip);

    /**
     * 记录异常日志
     */
    void recordErrorLog(Long userId, String module, String description,
                        String method, String params, String ip, String error);

    /**
     * 更新日志状态
     *
     * @param id     日志ID
     * @param status 状态
     * @param error  错误信息
     */
    void updateLogStatus(Long id, Integer status, String error);
}
