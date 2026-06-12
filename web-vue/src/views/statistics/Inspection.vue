<template>
  <div class="inspection-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="box-card">
          <template #header>
            <div class="card-header">
              <span>消防检查统计</span>
              <el-button type="primary" @click="refreshData">刷新数据</el-button>
            </div>
          </template>
          <el-row v-loading="loading" :gutter="20">
            <el-col :span="12">
              <div ref="statusChart" class="chart"></div>
            </el-col>
            <el-col :span="12">
              <div ref="locationChart" class="chart"></div>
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
import { getInspectionStatistics } from '@/api/statistics'
import { ElMessage } from 'element-plus'

// 图表实例
const statusChart = ref<HTMLElement>()
const locationChart = ref<HTMLElement>()
const trendChart = ref<HTMLElement>()

let statusChartInstance: EChartsType | null = null
let locationChartInstance: EChartsType | null = null
let trendChartInstance: EChartsType | null = null

// 加载状态
const loading = ref(false)

// 初始化检查状态分布图表
const initStatusChart = (data: any) => {
  if (!statusChart.value) return
  statusChartInstance = echarts.init(statusChart.value)
  const option = {
    title: {
      text: '检查状态分布',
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
        name: '检查状态',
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
            name: '正常',
            value: data?.normalCount || 0,
            itemStyle: { color: '#67C23A' }
          },
          {
            name: '异常',
            value: data?.abnormalCount || 0,
            itemStyle: { color: '#F56C6C' }
          },
          {
            name: '待检查',
            value: data?.pendingCount || 0,
            itemStyle: { color: '#E6A23C' }
          }
        ]
      }
    ]
  }
  statusChartInstance.setOption(option)
}

// 初始化检查位置分布图表
const initLocationChart = (data: any) => {
  if (!locationChart.value) return
  locationChartInstance = echarts.init(locationChart.value)
  
  // 默认的颜色数组，用于不同区域的颜色区分
  const colorPalette = [
    '#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399',
    '#9966CC', '#FF9966', '#6699CC', '#FF6666', '#99CC99'
  ]
  
  const option = {
    title: {
      text: '检查区域分布',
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
        name: '检查区域',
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
        data: data?.areaDistribution?.map((item: any, index: number) => ({
          name: item.area,
          value: item.count,
          itemStyle: { color: colorPalette[index % colorPalette.length] }
        })) || []
      }
    ]
  }
  locationChartInstance.setOption(option)
}

// 初始化检查趋势图表
const initTrendChart = (data: any) => {
  if (!trendChart.value) return
  trendChartInstance = echarts.init(trendChart.value)
  
  // 对趋势数据按时间排序
  const sortedTrendData = data?.trendData?.sort((a: any, b: any) => {
    return new Date(a.date).getTime() - new Date(b.date).getTime()
  }) || []
  
  const option = {
    title: {
      text: '检查趋势分析',
      left: 'center'
    },
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: ['检查数量'],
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
      data: sortedTrendData.map((item: any) => item.date)
    },
    yAxis: {
      type: 'value'
    },
    series: [
      {
        name: '检查数量',
        type: 'line',
        data: sortedTrendData.map((item: any) => item.count),
        smooth: true,
        itemStyle: {
          color: '#409EFF'
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            {
              offset: 0,
              color: 'rgba(64, 158, 255, 0.3)'
            },
            {
              offset: 1,
              color: 'rgba(64, 158, 255, 0.1)'
            }
          ])
        }
      }
    ]
  }
  trendChartInstance.setOption(option)
}

// 获取数据并初始化图表
const initCharts = async () => {
  try {
    loading.value = true
    const data = await getInspectionStatistics()
    console.log('消防检查统计数据:', data)
    initStatusChart(data)
    initLocationChart(data)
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
  statusChartInstance?.resize()
  locationChartInstance?.resize()
  trendChartInstance?.resize()
}

onMounted(() => {
  initCharts()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  statusChartInstance?.dispose()
  locationChartInstance?.dispose()
  trendChartInstance?.dispose()
})
</script>

<style scoped>
.inspection-container {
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