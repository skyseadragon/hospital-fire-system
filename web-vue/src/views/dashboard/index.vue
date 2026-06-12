<template>
  <div class="dashboard tech-dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20">
      <el-col :span="6" v-for="(item, index) in cards" :key="index">
        <div class="stat-card" :class="`stat-card-${index+1}`">
          <div class="card-icon">
            <el-icon><component :is="item.icon" /></el-icon>
          </div>
          <div class="card-body">
            <h3 class="card-title">{{ item.title }}</h3>
            <div class="card-value">{{ item.value }}</div>
            <div class="card-pending" v-if="item.pending !== undefined">
              待处理: {{ item.pending }}
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :span="16">
        <div class="chart-card">
          <div class="chart-header">
            <h3>趋势分析</h3>
          </div>
          <div ref="trendChartRef" class="chart"></div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="chart-card">
          <div class="chart-header">
            <h3>火灾等级分布</h3>
          </div>
          <div ref="fireLevelChartRef" class="chart"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row">
      <el-col :span="12">
        <div class="chart-card">
          <div class="chart-header">
            <h3>火灾事件分布</h3>
          </div>
          <div ref="fireEventChartRef" class="chart"></div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="chart-card">
          <div class="chart-header">
            <h3>消防检查统计</h3>
          </div>
          <div ref="inspectionChartRef" class="chart"></div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, computed } from 'vue'
import * as echarts from 'echarts'
import type { EChartsType } from 'echarts'
import { getSystemOverview } from '@/api/statistics'
import type { SystemOverviewVO } from '@/types/statistics'
import {
  Warning,
  List,
  ChatDotRound,
  VideoCamera
} from '@element-plus/icons-vue'

// 图表实例
const trendChart = ref<EChartsType>()
const fireEventChart = ref<EChartsType>()
const inspectionChart = ref<EChartsType>()
const fireLevelChart = ref<EChartsType>()

// DOM 引用
const trendChartRef = ref()
const fireEventChartRef = ref()
const inspectionChartRef = ref()
const fireLevelChartRef = ref()

// 统计数据
const statistics = ref<SystemOverviewVO>()

// 统计卡片数据计算
const cardData = computed(() => {
  if (!statistics.value) return {
    fireEvents: 0,
    inspections: 0,
    feedbacks: 0,
    onlineDevices: 0
  }

  return {
    fireEvents: statistics.value.todayFireEvents || 0,
    inspections: statistics.value.todayInspections || 0,
    feedbacks: statistics.value.todayFeedbacks || 0,
    onlineDevices: statistics.value.onlineDevices || 0
  }
})

// 处理状态数据计算
const statusData = computed(() => {
  if (!statistics.value?.pendingItems) {
    return {
      pendingFireEvents: 0,
      pendingInspections: 0,
      pendingFeedbacks: 0
    }
  }

  const { pendingItems } = statistics.value
  return {
    pendingFireEvents: pendingItems.fireEvents || 0,
    pendingInspections: pendingItems.inspections || 0,
    pendingFeedbacks: pendingItems.feedbacks || 0
  }
})

// 卡片数据
const cards = computed(() => [
  {
    title: '今日火灾事件',
    value: cardData.value.fireEvents,
    pending: statusData.value.pendingFireEvents,
    icon: 'Warning',
  },
  {
    title: '今日消防检查',
    value: cardData.value.inspections,
    pending: statusData.value.pendingInspections,
    icon: 'List',
  },
  {
    title: '今日用户反馈',
    value: cardData.value.feedbacks,
    pending: statusData.value.pendingFeedbacks,
    icon: 'ChatDotRound',
  },
  {
    title: '在线设备',
    value: cardData.value.onlineDevices,
    icon: 'VideoCamera',
  }
])

// 初始化
onMounted(async () => {
  try {
    // 获取统计数据
    const response = await getSystemOverview()
    console.log('获取到的统计数据:', response)
    statistics.value = response
    // 初始化图表
    if (statistics.value) {
      initCharts()
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
})

// 销毁图表
onBeforeUnmount(() => {
  trendChart.value?.dispose()
  fireEventChart.value?.dispose()
  inspectionChart.value?.dispose()
  fireLevelChart.value?.dispose()
})

// 初始化所有图表
const initCharts = () => {
  if (!statistics.value) return
  initTrendChart()
  initFireEventChart()
  initInspectionChart()
  initFireLevelChart()
}

// 初始化趋势图
const initTrendChart = () => {
  if (!statistics.value?.weeklyTrend || !trendChartRef.value) return
  trendChart.value = echarts.init(trendChartRef.value)
  
  // 按日期排序
  const sortedData = [...statistics.value.weeklyTrend].sort((a, b) => 
    new Date(a.date).getTime() - new Date(b.date).getTime()
  )
  
  trendChart.value.setOption({
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(0, 10, 30, 0.7)',
      borderColor: 'rgba(65, 105, 225, 0.3)',
      textStyle: {
        color: '#fff'
      }
    },
    legend: {
      // data: ['火灾事件', '消防检查', '用户反馈'],
      data: ['火灾事件', '消防检查'],
      textStyle: {
        color: '#e1e1e1'
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: sortedData.map(item => item.date),
      axisLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.2)'
        }
      },
      axisLabel: {
        color: '#e1e1e1'
      }
    },
    yAxis: {
      type: 'value',
      axisLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.2)'
        }
      },
      splitLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.1)'
        }
      },
      axisLabel: {
        color: '#e1e1e1'
      }
    },
    series: [
      {
        name: '火灾事件',
        type: 'line',
        smooth: true,
        data: sortedData.map(item => item.fireEvents),
        symbol: 'circle',
        symbolSize: 8,
        itemStyle: {
          color: '#FF4560'
        },
        lineStyle: {
          width: 3,
          shadowColor: 'rgba(255, 69, 96, 0.5)',
          shadowBlur: 10
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            {
              offset: 0,
              color: 'rgba(255, 69, 96, 0.5)'
            },
            {
              offset: 1,
              color: 'rgba(255, 69, 96, 0.05)'
            }
          ])
        }
      },
      {
        name: '消防检查',
        type: 'line',
        smooth: true,
        data: sortedData.map(item => item.inspections),
        symbol: 'circle',
        symbolSize: 8,
        itemStyle: {
          color: '#00CFDD'
        },
        lineStyle: {
          width: 3,
          shadowColor: 'rgba(0, 207, 221, 0.5)',
          shadowBlur: 10
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            {
              offset: 0,
              color: 'rgba(0, 207, 221, 0.5)'
            },
            {
              offset: 1,
              color: 'rgba(0, 207, 221, 0.05)'
            }
          ])
        }
      },
      // {
      //   name: '用户反馈',
      //   type: 'line',
      //   smooth: true,
      //   data: sortedData.map(item => item.feedbacks),
      //   symbol: 'circle',
      //   symbolSize: 8,
      //   itemStyle: {
      //     color: '#0090FF'
      //   },
      //   lineStyle: {
      //     width: 3,
      //     shadowColor: 'rgba(0, 144, 255, 0.5)',
      //     shadowBlur: 10
      //   },
      //   areaStyle: {
      //     color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
      //       {
      //         offset: 0,
      //         color: 'rgba(0, 144, 255, 0.5)'
      //       },
      //       {
      //         offset: 1,
      //         color: 'rgba(0, 144, 255, 0.05)'
      //       }
      //     ])
      //   }
      // }
    ]
  })
  
  // 自适应窗口大小
  window.addEventListener('resize', () => trendChart.value?.resize())
}

// 初始化火灾事件图表
const initFireEventChart = () => {
  if (!statistics.value?.recentAlarms || !fireEventChartRef.value) return
  fireEventChart.value = echarts.init(fireEventChartRef.value)
  
  // 按位置统计事件数量
  const locationCount = statistics.value.recentAlarms.reduce((acc: Record<string, number>, item) => {
    const location = (item as any).location || '未知位置'
    acc[location] = (acc[location] || 0) + 1
    return acc
  }, {})
  
  // 转换数据并排序
  const sortedData = Object.entries(locationCount)
    .sort((a, b) => b[1] - a[1])
    .map(([location, count], index) => ({
      name: location,
      value: count,
      itemStyle: { 
        // 科技感颜色
        color: [
          '#FF4560', // 亮红色
          '#00CFDD', // 青色
          '#0090FF', // 蓝色
          '#A347FF', // 紫色
          '#FFAB2F', // 橙色
          '#7049FF', // 深紫色
          '#00E396', // 绿色
          '#008FFB', // 深蓝色
          '#FEB019', // 黄色
          '#FF455F'  // 粉红色
        ][index % 10] // 循环使用这10种颜色
      }
    }))
  
  fireEventChart.value.setOption({
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}次 ({d}%)',
      backgroundColor: 'rgba(0, 10, 30, 0.7)',
      borderColor: 'rgba(65, 105, 225, 0.3)',
      textStyle: {
        color: '#fff'
      }
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      textStyle: {
        color: '#e1e1e1'
      },
      data: sortedData.map(item => item.name)
    },
    series: [
      {
        type: 'pie',
        radius: '70%',
        center: ['60%', '50%'],
        data: sortedData,
        roseType: 'radius',
        label: {
          color: '#e1e1e1',
          formatter: '{b}: {c}次\n{d}%'
        },
        emphasis: {
          itemStyle: {
            shadowBlur: 20,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 144, 255, 0.5)'
          }
        },
        itemStyle: {
          borderColor: 'rgba(0, 10, 30, 0.8)',
          borderWidth: 2
        }
      }
    ]
  })
  
  // 自适应窗口大小
  window.addEventListener('resize', () => fireEventChart.value?.resize())
}

// 初始化消防检查图表
const initInspectionChart = () => {
  if (!statistics.value?.inspectionStatus || !inspectionChartRef.value) return
  inspectionChart.value = echarts.init(inspectionChartRef.value)
  
  const data = [
    {
      name: '正常',
      value: statistics.value.inspectionStatus['completed'] || 0,  // 使用 completed 表示正常
      itemStyle: { color: '#00E396' }  // 绿色表示正常
    },
    {
      name: '异常',
      value: statistics.value.inspectionStatus['abnormal'] || 0,
      itemStyle: { color: '#FF4560' }  // 红色表示异常
    }
  ].filter(item => item.value > 0)
  
  inspectionChart.value.setOption({
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}次 ({d}%)',
      backgroundColor: 'rgba(0, 10, 30, 0.7)',
      borderColor: 'rgba(65, 105, 225, 0.3)',
      textStyle: {
        color: '#fff'
      }
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      textStyle: {
        color: '#e1e1e1'
      },
      data: data.map(item => item.name)
    },
    series: [
      {
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['60%', '50%'],
        avoidLabelOverlap: false,
        data: data,
        label: {
          show: true,
          position: 'inside',
          color: '#fff',
          formatter: '{d}%',
          fontSize: 16,
          fontWeight: 'bold'
        },
        labelLine: {
          show: false
        },
        emphasis: {
          itemStyle: {
            shadowBlur: 20,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 255, 144, 0.5)'
          },
          label: {
            show: true,
            fontSize: 18,
            fontWeight: 'bold'
          }
        },
        itemStyle: {
          borderColor: 'rgba(0, 10, 30, 0.8)',
          borderWidth: 2
        }
      }
    ]
  })
  
  // 自适应窗口大小
  window.addEventListener('resize', () => inspectionChart.value?.resize())
}

// 初始化火灾等级图表
const initFireLevelChart = () => {
  if (!statistics.value?.recentAlarms || !fireLevelChartRef.value) return
  fireLevelChart.value = echarts.init(fireLevelChartRef.value)
  
  // 按等级统计火灾事件数量
  const levelCount: Record<number, number> = {
    1: 0, // 可疑火情
    2: 0, // 轻微火情
    3: 0, // 中等火情
    4: 0, // 严重火情
    5: 0  // 特别严重
  }
  
  statistics.value.recentAlarms.forEach(item => {
    if (item.level >= 1 && item.level <= 5) {
      levelCount[item.level]++
    }
  })

  fireLevelChart.value.setOption({
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)',
      backgroundColor: 'rgba(0, 10, 30, 0.7)',
      borderColor: 'rgba(65, 105, 225, 0.3)',
      textStyle: {
        color: '#fff'
      }
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      textStyle: {
        color: '#e1e1e1'
      },
      data: ['可疑火情', '轻微火情', '中等火情', '严重火情', '特别严重']
    },
    series: [
      {
        type: 'pie',
        radius: ['30%', '70%'],
        center: ['60%', '50%'],
        data: [
          { 
            name: '可疑火情', 
            value: levelCount[1],
            itemStyle: { color: '#8E9BFF' }
          },
          { 
            name: '轻微火情', 
            value: levelCount[2],
            itemStyle: { color: '#00E396' }
          },
          { 
            name: '中等火情', 
            value: levelCount[3],
            itemStyle: { color: '#FFAB2F' }
          },
          { 
            name: '严重火情', 
            value: levelCount[4],
            itemStyle: { color: '#FF4560' }
          },
          { 
            name: '特别严重', 
            value: levelCount[5],
            itemStyle: { color: '#FF1010' }
          }
        ].filter(item => item.value > 0), // 只显示有数据的等级
        roseType: 'area',
        label: {
          color: '#e1e1e1'
        },
        labelLine: {
          smooth: 0.2,
          length: 10,
          length2: 20,
          lineStyle: {
            color: 'rgba(255, 255, 255, 0.3)'
          }
        },
        emphasis: {
          itemStyle: {
            shadowBlur: 20,
            shadowOffsetX: 0,
            shadowColor: 'rgba(255, 69, 96, 0.5)'
          }
        },
        itemStyle: {
          borderColor: 'rgba(0, 10, 30, 0.8)',
          borderWidth: 2
        }
      }
    ]
  })
  
  // 自适应窗口大小
  window.addEventListener('resize', () => fireLevelChart.value?.resize())
}
</script>

<style lang="scss" scoped>
.tech-dashboard {
  padding: 20px;
  background-color: #0a1929;
  background-image: 
    radial-gradient(circle at 25% 25%, rgba(5, 25, 55, 0.7) 0%, transparent 50%),
    radial-gradient(circle at 75% 75%, rgba(5, 25, 55, 0.7) 0%, transparent 50%);
  min-height: 100vh;
  color: #e1e1e1;

  .stat-card {
    background: linear-gradient(135deg, rgba(10, 25, 41, 0.95), rgba(5, 15, 30, 0.95));
    border-radius: 12px;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
    padding: 20px;
    position: relative;
    overflow: hidden;
    transition: all 0.3s ease;
    height: 160px;
    margin-bottom: 20px;
    border: 1px solid rgba(65, 105, 225, 0.3);
    display: flex;
    align-items: center;
    
    &:hover {
      transform: translateY(-5px);
      box-shadow: 0 8px 25px rgba(0, 144, 255, 0.2);
      border-color: rgba(0, 144, 255, 0.5);
    }

    &::before {
      content: '';
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 3px;
      background: linear-gradient(90deg, transparent, var(--highlight-color), transparent);
      opacity: 0.7;
    }
    
    .card-icon {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 60px;
      height: 60px;
      border-radius: 50%;
      margin-right: 20px;
      background: rgba(0, 0, 0, 0.2);
      box-shadow: 0 0 15px var(--highlight-color);
      
      .el-icon {
        font-size: 28px;
        color: var(--highlight-color);
      }
    }
    
    .card-body {
      flex: 1;
    }
    
    .card-title {
      font-size: 16px;
      margin: 0 0 15px 0;
      color: #e1e1e1;
      font-weight: normal;
    }
    
    .card-value {
      font-size: 28px;
      font-weight: bold;
      margin-bottom: 8px;
      color: var(--highlight-color);
      text-shadow: 0 0 10px rgba(255, 255, 255, 0.2);
    }
    
    .card-pending {
      font-size: 14px;
      color: rgba(255, 255, 255, 0.6);
    }
  }

  .stat-card-1 {
    --highlight-color: #FF4560;
  }
  
  .stat-card-2 {
    --highlight-color: #00CFDD;
  }
  
  .stat-card-3 {
    --highlight-color: #0090FF;
  }
  
  .stat-card-4 {
    --highlight-color: #A347FF;
  }

  .chart-row {
    margin-top: 20px;
  }

  .chart-card {
    background: linear-gradient(135deg, rgba(10, 25, 41, 0.95), rgba(5, 15, 30, 0.95));
    border-radius: 12px;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
    padding: 0;
    position: relative;
    overflow: hidden;
    transition: all 0.3s ease;
    border: 1px solid rgba(65, 105, 225, 0.3);
    margin-bottom: 20px;
    
    &:hover {
      box-shadow: 0 8px 25px rgba(0, 144, 255, 0.2);
      border-color: rgba(0, 144, 255, 0.5);
    }
    
    .chart-header {
      padding: 15px 20px;
      border-bottom: 1px solid rgba(255, 255, 255, 0.1);
      
      h3 {
        margin: 0;
        font-size: 18px;
        color: #e1e1e1;
        font-weight: normal;
      }
    }
    
    .chart {
      height: 300px;
      padding: 10px;
    }
  }

  @media (max-width: 768px) {
    padding: 15px;
    
    .stat-card {
      height: auto;
      padding: 15px;
      
      .card-icon {
        width: 50px;
        height: 50px;
        
        .el-icon {
          font-size: 24px;
        }
      }
      
      .card-value {
        font-size: 24px;
      }
    }
    
    .chart-card {
      .chart {
        height: 250px;
      }
    }
  }
}
</style> 