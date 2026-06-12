// 消防检查记录
export interface InspectionRecord {
  id: number
  inspectorId: number
  inspectorName?: string
  inspectionTime: string
  location: string
  result: string
  status: number
  imageUrls?: string
  createTime?: string
  updateTime?: string
}

// 检查状态
export enum InspectionStatus {
  ABNORMAL = 0, // 异常
  NORMAL = 1,   // 正常
}

// 检查记录列表查询参数
export interface InspectionRecordQueryParams {
  current: number
  size: number
  location?: string
  status?: number
  startTime?: string
  endTime?: string
}

// 检查记录列表响应
export interface InspectionRecordListResult {
  records: InspectionRecord[]
  total: number
  size: number
  current: number
}

// 创建检查记录参数
export interface InspectionRecordCreateParams {
  inspectorId: number
  inspectionTime: string
  location: string
  result: string
  status: number
  imageUrls?: string
}

// 更新检查记录参数
export interface InspectionRecordUpdateParams {
  id: number
  inspectionTime: string
  location: string
  result: string
  status: number
  imageUrls?: string
} 