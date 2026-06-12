import dayjs from 'dayjs'
import { FeedbackType, FeedbackStatus } from '@/types/feedback'
import { LogType, LogStatus } from '@/types/log'

// 格式化日期时间
export function formatDateTime(date?: string) {
  if (!date) return '-'
  return dayjs(date).format('YYYY-MM-DD HH:mm:ss')
}

// 格式化日期
export const formatDate = (date: string | number | Date) => {
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return year + '-' + month + '-' + day
}

// 格式化文件大小
export const formatFileSize = (size: number) => {
  if (size < 1024) {
    return size + ' B'
  } else if (size < 1024 * 1024) {
    return (size / 1024).toFixed(2) + ' KB'
  } else if (size < 1024 * 1024 * 1024) {
    return (size / (1024 * 1024)).toFixed(2) + ' MB'
  } else {
    return (size / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
  }
}

// 格式化火灾等级
export const formatFireLevel = (level: number) => {
  const levelMap: Record<number, string> = {
    0: '未检测到',
    1: '可疑火情',
    2: '轻微火情',
    3: '中等火情',
    4: '严重火情',
    5: '特别严重'
  }
  return levelMap[level] || '未知等级'
}

// 格式化反馈类型
export const formatFeedbackType = (type: number) => {
  const typeMap: Record<number, string> = {
    1: '设备故障',
    2: '系统建议',
    3: '其他问题'
  }
  return typeMap[type] || '未知类型'
}

// 格式化处理状态
export function formatStatus(status?: number) {
  switch (status) {
    case FeedbackStatus.PENDING:
      return '未处理'
    case FeedbackStatus.PROCESSING:
      return '处理中'
    case FeedbackStatus.HANDLED:
      return '已处理'
    case LogStatus.FAIL:
      return '失败'
    case LogStatus.SUCCESS:
      return '成功'
    default:
      return '-'
  }
}

// 格式化用户角色
export const formatRole = (role: number) => {
  const roles = ['普通用户', '管理员']
  return roles[role] || '未知'
}

// 格式化设备状态
export const formatDeviceStatus = (status: number) => {
  const statusMap: Record<number, string> = {
    0: '离线',
    1: '在线',
    2: '故障'
  }
  return statusMap[status] || '未知状态'
}

// 格式化日志类型
export function formatLogType(type?: number) {
  switch (type) {
    case LogType.LOGIN:
      return '登录日志'
    case LogType.OPERATION:
      return '操作日志'
    case LogType.ERROR:
      return '异常日志'
    default:
      return '-'
  }
} 