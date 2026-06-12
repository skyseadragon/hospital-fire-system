import request from './request'
import type {
  FireEventStatisticsVO,
  DeviceStatusStatisticsVO,
  InspectionStatisticsVO,
  FeedbackStatisticsVO,
  SystemOverviewVO
} from '@/types/statistics'

// 获取火灾事件统计数据
export const getFireEventStatistics = (params?: { startTime?: string; endTime?: string }) => {
  return request.get<FireEventStatisticsVO>('/statistics/fire-event', { params })
}

// 获取设备状态统计数据
export const getDeviceStatusStatistics = () => {
  return request.get<DeviceStatusStatisticsVO>('/statistics/device-status')
}

// 获取消防检查统计数据
export const getInspectionStatistics = (params?: { startTime?: string; endTime?: string }) => {
  return request.get<InspectionStatisticsVO>('/statistics/inspection', { params })
}

// 获取用户反馈统计数据
export const getFeedbackStatistics = (params?: { startTime?: string; endTime?: string }) => {
  return request.get<FeedbackStatisticsVO>('/statistics/feedback', { params })
}

// 获取系统概览统计数据
export const getSystemOverview = () => {
  return request.get<SystemOverviewVO>('/statistics/overview')
} 