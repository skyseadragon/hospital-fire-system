// 系统日志
export interface Log {
  id: number
  userId: number
  userName?: string
  type: number
  module: string
  description: string
  method: string
  params?: string
  ip: string
  location?: string
  status: number
  error?: string
  createTime?: string
}

// 日志类型
export enum LogType {
  LOGIN = 1,    // 登录日志
  OPERATION = 2, // 操作日志
  ERROR = 3,     // 异常日志
}

// 操作状态
export enum LogStatus {
  FAILURE = 0,    // 失败
  SUCCESS = 1,    // 成功
}

// 日志列表查询参数
export interface LogQueryParams {
  current: number
  size: number
  type?: number
  status?: number
  startTime?: string
  endTime?: string
}

// 日志列表响应
export interface LogListResult {
  records: Log[]
  total: number
  size: number
  current: number
}

// 创建日志参数
export interface LogCreateParams {
  type: number
  module: string
  description: string
  method: string
  params?: string
  status: number
  error?: string
  userId?: number
}

// 更新日志状态参数
export interface LogUpdateStatusParams {
  id: number
  status: number
  error?: string
} 