import request from './request'
import type {
  InspectionRecord,
  InspectionRecordQueryParams,
  InspectionRecordListResult,
  InspectionRecordCreateParams,
  InspectionRecordUpdateParams,
} from '@/types/inspection'

// 获取检查记录列表
export function getInspectionRecordList(params: InspectionRecordQueryParams) {
  return request.get<InspectionRecordListResult>('/inspection-record/page', { params })
}

// 获取检查记录详情
export function getInspectionRecordById(id: number) {
  return request.get<InspectionRecord>(`/inspection-record/${id}`)
}

// 创建检查记录
export function createInspectionRecord(data: InspectionRecordCreateParams) {
  return request.post<void>('/inspection-record', data)
}

// 更新检查记录
export function updateInspectionRecord(data: InspectionRecordUpdateParams) {
  return request.put<void>('/inspection-record', data)
}

// 删除检查记录
export function deleteInspectionRecord(id: number) {
  return request.delete<void>(`/inspection-record/${id}`)
} 