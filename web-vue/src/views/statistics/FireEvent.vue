<!-- 火灾事件统计页面 -->
<template>
  <div class="fire-event-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="box-card">
          <template #header>
            <div class="card-header">
              <span>火灾事件统计</span>
              <el-button type="primary" @click="refreshData">刷新数据</el-button>
            </div>
          </template>
          <el-row v-loading="loading" :gutter="20">
            <el-col :span="12">
              <div ref="levelChart" class="chart"></div>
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
import { getFireEventStatistics } from '@/api/statistics'
import { ElMessage } from 'element-plus'

// 图表实例
const levelChart = ref<HTMLElement>()
const locationChart = ref<HTMLElement>()
const trendChart = ref<HTMLElement>()

let levelChartInstance: EChartsType | null = null
let locationChartInstance: EChartsType | null = null
let trendChartInstance: EChartsType | null = null

// 加载状态
const loading = ref(false)

// 初始化火灾等级分布图表
const initLevelChart = (data: any) => {
  if (!levelChart.value) return
  levelChartInstance = echarts.init(levelChart.value)
  const option = {
    title: {
      text: '火灾等级分布',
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
        name: '火灾等级',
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
        data: data?.typeDistribution?.map((item: any) => {
          let name = '未知'
          let color = '#909399' // 默认颜色
          
          switch (item.level) {
            case 0:
              name = '无火情'
              color = '#909399' // info
              break
            case 1:
              name = '可疑火情'
              color = '#409EFF' // primary
              break
            case 2:
              name = '轻微火情'
              color = '#67C23A' // success
              break
            case 3:
              name = '中等火情'
              color = '#E6A23C' // warning
              break
            case 4:
              name = '严重火情'
              color = '#F56C6C' // danger
              break
            case 5:
              name = '特别严重'
              color = '#FF0000' // danger
              break
          }
          
          return {
            name,
            value: item.count,
            itemStyle: { color }
          }
        }) || []
      }
    ]
  }
  levelChartInstance.setOption(option)
}

// 初始化火灾位置分布图表
const initLocationChart = (data: any) => {
  if (!locationChart.value) return
  locationChartInstance = echarts.init(locationChart.value)
  const option = {
    title: {
      text: '火灾位置分布',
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
        name: '火灾位置',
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
        data: data?.locationHeatmap?.map((item: any, index: number) => {
          // 使用预定义的颜色数组来区分不同位置
          const colors = [
            '#409EFF', // 蓝色
            '#67C23A', // 绿色
            '#E6A23C', // 橙色
            '#F56C6C', // 红色
            '#909399', // 灰色
            '#8E44AD', // 紫色
            '#2ECC71', // 翠绿
            '#F1C40F', // 黄色
            '#E67E22', // 橘色
            '#16A085'  // 青色
          ]
          return {
            name: item.location,
            value: item.count,
            itemStyle: {
              color: colors[index % colors.length]
            }
          }
        }) || []
      }
    ]
  }
  locationChartInstance.setOption(option)
}

// 初始化火灾趋势图表
const initTrendChart = (data: any) => {
  if (!trendChart.value) return
  trendChartInstance = echarts.init(trendChart.value)
  const option = {
    title: {
      text: '火灾趋势分析',
      left: 'center'
    },
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: ['火灾事件数'],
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
      data: data?.trendData?.map((item: any) => item.date) || []
    },
    yAxis: {
      type: 'value'
    },
    series: [
      {
        name: '火灾事件数',
        type: 'line',
        data: data?.trendData?.map((item: any) => item.count) || [],
        smooth: true,
        itemStyle: {
          color: '#F56C6C'
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            {
              offset: 0,
              color: 'rgba(245, 108, 108, 0.3)'
            },
            {
              offset: 1,
              color: 'rgba(245, 108, 108, 0.1)'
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
    const data = await getFireEventStatistics()
    console.log('火灾事件统计数据:', data)
    initLevelChart(data)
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
  levelChartInstance?.resize()
  locationChartInstance?.resize()
  trendChartInstance?.resize()
}

onMounted(() => {
  initCharts()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  levelChartInstance?.dispose()
  locationChartInstance?.dispose()
  trendChartInstance?.dispose()
})
</script>

<style scoped>
.fire-event-container {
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