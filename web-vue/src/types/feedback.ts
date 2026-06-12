// 用户反馈
export interface Feedback {
  id: number
  userId: number
  userName?: string
  type: number
  content: string
  status: number
  reply?: string
  createTime?: string
  updateTime?: string
}

// 反馈类型
export enum FeedbackType {
  REPAIR = 1,    // 故障报修
  SUGGESTION = 2, // 意见建议
  OTHER = 3,     // 其他
}

// 处理状态
export enum FeedbackStatus {
  PENDING = 0,    // 未处理
  PROCESSING = 1, // 处理中
  HANDLED = 2,    // 已处理
}

// 反馈列表查询参数
export interface FeedbackQueryParams {
  current: number
  size: number
  userId?: number
  userName?: string
  type?: number
  status?: number
  startTime?: string
  endTime?: string
}

// 反馈列表响应
export interface FeedbackListResult {
  records: Feedback[]
  total: number
  size: number
  current: number
}

// 创建反馈参数
export interface FeedbackCreateParams {
  userId: number
  type: number
  content: string
}

// 回复反馈参数
export interface FeedbackReplyParams {
  id: number
  status: number
  reply: string
} 