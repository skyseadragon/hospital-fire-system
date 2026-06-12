// 火灾事件
export interface FireEvent {
  id: number
  cameraId: number
  cameraName?: string
  eventTime: string
  location: string
  level: number
  status: number
  imageUrl?: string
  description?: string
  handlerId?: number
  handlerName?: string
  handleTime?: string
  handleResult?: string
  createTime?: string
  updateTime?: string
}

// 火灾等级
export enum FireLevel {
  LEVEL1 = 1, // 轻微
  LEVEL2 = 2, // 一般
  LEVEL3 = 3, // 严重
  LEVEL4 = 4, // 特别严重
  LEVEL5 = 5, // 灾难级
}

// 处理状态
export enum FireStatus {
  PENDING = 0,   // 未处理
  PROCESSING = 1, // 处理中
  HANDLED = 2,   // 已处理
}

// 火灾事件列表查询参数
export interface FireEventQueryParams {
  current: number
  size: number
  cameraId?: number
  location?: string
  level?: number
  status?: number
  handlerId?: number
  startTime?: string
  endTime?: string
}

// 火灾事件列表响应
export interface FireEventListResult {
  records: FireEvent[]
  total: number
  size: number
  current: number
}

// 创建火灾事件参数
export interface FireEventCreateParams {
  cameraId: number
  eventTime: string
  location: string
  level: number
  status?: number  // 0: 待处理, 1: 处理中, 2: 稍后处理
  imageUrl?: string
  description?: string
}

// 处理火灾事件参数
export interface FireEventHandleParams {
  id: number
  handlerId: number
  handleResult: string
} 