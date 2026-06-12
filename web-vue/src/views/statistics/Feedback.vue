<!-- 用户反馈统计页面 -->
<template>
  <div class="feedback-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="box-card">
          <template #header>
            <div class="card-header">
              <span>用户反馈统计</span>
              <el-button type="primary" @click="refreshData">刷新数据</el-button>
            </div>
          </template>
          <el-row v-loading="loading" :gutter="20">
            <el-col :span="12">
              <div ref="typeChart" class="chart"></div>
            </el-col>
            <el-col :span="12">
              <div ref="statusChart" class="chart"></div>
            </el-col>
          </el-row>
          <el-row :gutter="20" class="mt-4">
            <el-col :span="24">
              <div ref="trendChart" class="chart"></div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import type { EChartsType } from 'echarts'
import { getFeedbackStatistics } from '@/api/statistics'
import { ElMessage } from 'element-plus'

// 图表实例
const typeChart = ref<HTMLElement>()
const statusChart = ref<HTMLElement>()
const trendChart = ref<HTMLElement>()

let typeChartInstance: EChartsType | null = null
let statusChartInstance: EChartsType | null = null
let trendChartInstance: EChartsType | null = null

// 加载状态
const loading = ref(false)

// 初始化反馈类型分布图表
const initTypeChart = (data: any) => {
  if (!typeChart.value) return
  typeChartInstance = echarts.init(typeChart.value)
  const option = {
    title: {
      text: '反馈类型分布',
      left: 'center'
    },
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left'
    },
    series: [
      {
        name: '反馈类型',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: '20',
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: data?.typeDistribution?.map((item: any) => ({
          name: getFeedbackTypeName(item.type),
          value: item.count,
          itemStyle: {
            color: getFeedbackTypeColor(item.type)
          }
        })) || []
      }
    ]
  }
  typeChartInstance.setOption(option)
}

// 初始化反馈状态分布图表
const initStatusChart = (data: any) => {
  if (!statusChart.value) return
  statusChartInstance = echarts.init(statusChart.value)
  const option = {
    title: {
      text: '反馈状态分布',
      left: 'center'
    },
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left'
    },
    series: [
      {
        name: '反馈状态',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: '20',
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: [
          {
            name: '已处理',
            value: data?.handledCount || 0,
            itemStyle: { color: '#67C23A' }
          },
          {
            name: '处理中',
            value: data?.processingCount || 0,
            itemStyle: { color: '#409EFF' }
          },
          {
            name: '待处理',
            value: data?.pendingCount || 0,
            itemStyle: { color: '#E6A23C' }
          }
        ]
      }
    ]
  }
  statusChartInstance.setOption(option)
}

// 初始化反馈趋势图表
const initTrendChart = (data: any) => {
  if (!trendChart.value) return
  trendChartInstance = echarts.init(trendChart.value)

  // 定义颜色数组，用于不同来源的颜色区分
  const colorPalette = [
    '#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399',
    '#9966CC', '#FF9966', '#6699CC', '#FF6666', '#99CC99'
  ]

  // 处理重复的来源数据
  const sourceData = data?.sourceDistribution?.reduce((acc: any, curr: any) => {
    const existingSource = acc.find((item: any) => item.source === curr.source)
    if (existingSource) {
      existingSource.count += curr.count
    } else {
      acc.push({ ...curr })
    }
    return acc
  }, []) || []

  const option = {
    title: {
      text: '反馈来源分布',
      left: 'center'
    },
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: ['反馈数量'],
      top: 30
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: sourceData.map((item: any) => item.source)
    },
    yAxis: {
      type: 'value'
    },
    series: [
      {
        name: '反馈数量',
        type: 'bar',
        data: sourceData.map((item: any, index: number) => ({
          value: item.count,
          itemStyle: {
            color: colorPalette[index % colorPalette.length]
          }
        })),
        label: {
          show: true,
          position: 'top'
        }
      }
    ]
  }
  trendChartInstance.setOption(option)
}

// 获取反馈类型名称
const getFeedbackTypeName = (type: number) => {
  switch (type) {
    case 1:
      return '功能建议'
    case 2:
      return '问题反馈'
    case 3:
      return '其他'
    default:
      return '未知'
  }
}

// 获取反馈类型颜色
const getFeedbackTypeColor = (type: number) => {
  switch (type) {
    case 1:
      return '#409EFF'
    case 2:
      return '#F56C6C'
    case 3:
      return '#E6A23C'
    default:
      return '#909399'
  }
}

// 获取数据并初始化图表
const initCharts = async () => {
  try {
    loading.value = true
    const data = await getFeedbackStatistics()
    console.log('用户反馈统计数据:', data)
    initStatusChart(data)
    initTypeChart(data)
    initTrendChart(data)
  } catch (error) {
    ElMessage.error('获取数据失败')
    console.error(error)
  } finally {
    loading.value = false
  }
}

// 刷新数据
const refreshData = () => {
  initCharts()
}

// 监听窗口大小变化
const handleResize = () => {
  typeChartInstance?.resize()
  statusChartInstance?.resize()
  trendChartInstance?.resize()
}

onMounted(() => {
  initCharts()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  typeChartInstance?.dispose()
  statusChartInstance?.dispose()
  trendChartInstance?.dispose()
})
</script>

<style scoped>
.feedback-container {
  padding: 20px;
}

.box-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart {
  height: 400px;
  width: 100%;
}

.mt-4 {
  margin-top: 20px;
}
</style> 