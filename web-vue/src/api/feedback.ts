import request from './request'
import type {
  Feedback,
  FeedbackQueryParams,
  FeedbackListResult,
  FeedbackCreateParams,
  FeedbackReplyParams,
} from '@/types/feedback'

// 获取反馈列表
export function getFeedbackList(params: FeedbackQueryParams) {
  return request.get<FeedbackListResult>('/feedback/page', { params })
}

// 获取反馈详情
export function getFeedbackById(id: number) {
  return request.get<Feedback>(`/feedback/${id}`)
}

// 创建反馈
export function createFeedback(data: FeedbackCreateParams) {
  return request.post<void>('/feedback', data)
}

// 回复反馈
export function replyFeedback(data: FeedbackReplyParams) {
  return request.put<void>('/feedback', data)
}

// 删除反馈
export function deleteFeedback(id: number) {
  return request.delete<void>(`/feedback/${id}`)
} 