import request from './request'
import type {
  FireEvent,
  FireEventQueryParams,
  FireEventListResult,
  FireEventCreateParams,
  FireEventHandleParams,
} from '@/types/fire'
import type { PageQuery, PageResult } from '@/types/common'

// 获取火灾事件列表
export const getFireEventList = (params: FireEventQueryParams) => {
  return request.get<FireEventListResult>('/fire-event/page', { params })
}

// 获取火灾事件详情
export const getFireEventById = (id: number) => {
  return request.get<FireEvent>(`/fire-event/${id}`)
}

// 创建火灾事件
export const createFireEvent = (data: FireEventCreateParams) => {
  return request.post<number>('/fire-event', data)
}

// 更新火灾事件
export const updateFireEvent = (data: Partial<FireEvent>) => {
  return request.put<void>(`/fire-event/${data.id}`, data)
}

// 删除火灾事件
export const deleteFireEvent = (id: number) => {
  return request.delete<void>(`/fire-event/${id}`)
}

// 批量删除火灾事件
export const batchDeleteFireEvents = (ids: number[]) => {
  return request.delete<void>('/fire-event/batch', { data: ids })
}

// 处理火灾事件
export const handleFireEvent = (data: FireEventHandleParams) => {
  return request.post<void>(`/fire-event/${data.id}/handle`, data)
}

// 更新火灾事件状态
export const updateFireEventStatus = (id: number, status: number) => {
  return request.put<void>(`/fire-event/${id}/status`, { status })
} 