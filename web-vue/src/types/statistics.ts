// 统计数据接口
export interface StatisticsVO {
  // 火灾事件等级分布
  fireEventLevelCount: Record<number, number>
  // 火灾事件处理状态分布
  fireEventStatusCount: Record<number, number>
  // 火灾事件趋势
  fireEventTrend: Record<string, number>
  // 摄像头设备状态分布
  cameraStatusCount: Record<number, number>
  // 消防检查结果分布
  inspectionStatusCount: Record<number, number>
  // 消防检查趋势
  inspectionTrend: Record<string, number>
  // 用户反馈类型分布
  feedbackTypeCount: Record<number, number>
  // 用户反馈处理状态分布
  feedbackStatusCount: Record<number, number>
  // 用户反馈趋势
  feedbackTrend: Record<string, number>
  // 高危区域Top5
  dangerousAreaTop5: Array<{
    location: string
    count: number
  }>
}

// 火灾事件统计
export interface FireEventStatisticsVO {
  // 总数统计
  total: number
  processing: number
  processed: number
  // 趋势数据
  trend: {
    date: string
    count: number
  }[]
  // 类型分布
  typeDistribution: {
    type: string
    count: number
  }[]
  // 热力图数据
  heatmap: {
    location: string
    count: number
  }[]
}

// 设备状态统计
export interface DeviceStatusStatisticsVO {
  // 总数统计
  total: number
  online: number
  offline: number
  fault: number
  // 状态分布
  statusDistribution: {
    status: number
    count: number
  }[]
  // 在线率趋势
  onlineRateTrend: {
    date: string
    rate: number
  }[]
  // 故障类型分布
  faultTypeDistribution: {
    type: string
    count: number
  }[]
}

// 消防检查统计
export interface InspectionStatisticsVO {
  // 总数统计
  total: number
  normal: number
  abnormal: number
  // 趋势数据
  trend: {
    date: string
    count: number
  }[]
  // 类型分布
  typeDistribution: {
    type: string
    count: number
  }[]
  // 完成率
  completionRate: number
}

// 用户反馈统计
export interface FeedbackStatisticsVO {
  // 总数统计
  total: number
  pending: number
  processing: number
  resolved: number
  // 趋势数据
  trend: {
    date: string
    count: number
  }[]
  // 类型分布
  typeDistribution: {
    type: string
    count: number
  }[]
  // 来源分布
  sourceDistribution: {
    source: string
    count: number
  }[]
  // 满意度评分
  satisfactionScore: number
  // 平均处理时间(小时)
  avgProcessingTime: number
}

// 系统概览数据
export interface SystemOverviewVO {
  // 今日数据
  todayFireEvents: number
  todayInspections: number
  todayFeedbacks: number
  onlineDevices: number
  
  // 系统运行天数
  runningDays: number
  
  // 本周事件趋势
  weeklyTrend: Array<{
    date: string
    fireEvents: number
    inspections: number
    feedbacks: number
  }>
  
  // 设备状态分布
  deviceStatus: Array<{
    status: number
    count: number
  }>
  
  // 近期告警TOP5
  recentAlarms: Array<{
    id: number
    time: string
    location: string
    level: number
    type: string | null
    status: number
  }>
  
  // 待处理事项
  pendingItems: {
    fireEvents: number
    inspections: number
    feedbacks: number
  }

  // 检查状态
  inspectionStatus: {
    abnormal: number
    completed: number
  }
} 