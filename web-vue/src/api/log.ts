import request from './request'
import type {
  Log,
  LogQueryParams,
  LogListResult,
  LogCreateParams,
  LogUpdateStatusParams
} from '@/types/log'

// 获取日志列表
export function getLogList(params: LogQueryParams) {
  return request.get<LogListResult>('/log/page', { params })
}

// 获取日志详情
export function getLogById(id: number) {
  return request.get<Log>(`/log/${id}`)
}

// 删除日志
export function deleteLog(id: number) {
  return request.delete<void>(`/log/${id}`)
}

// 清空日志
export function clearLog() {
  return request.delete<void>('/log/clear')
}

// 创建日志
export function createLog(data: LogCreateParams) {
  return request.post<void>('/log', data)
}

// 更新日志状态
export function updateLogStatus(data: LogUpdateStatusParams) {
  return request.put<void>('/log/status', data)
} 