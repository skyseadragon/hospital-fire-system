<template>
  <div class="monitor">
    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="left">
        <el-radio-group v-model="layout" size="large">
          <el-radio-button :value="1">
            <el-icon><Monitor /></el-icon>
          </el-radio-button>
          <el-radio-button :value="4">
            <el-icon><Grid /></el-icon>
          </el-radio-button>
          <el-radio-button :value="9">
            <el-icon><Grid /></el-icon>
          </el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div class="monitor-container">
      <!-- 左侧主画面区域 -->
      <div class="main-video">
        <template v-if="displayCameras.length > 0">
          <div class="video-grid" :class="'grid-' + layout">
            <div v-for="camera in displayCameras" :key="camera.id" class="video-item">
              <VideoPlayer
                :camera="camera"
                :is-active="wsClient.isConnected()"
                @click="handleCameraClick"
              />
            </div>
          </div>
        </template>
        <template v-else>
          <div class="empty-state">
            <el-empty 
              description="请从右侧列表选择要查看的摄像头"
              :image-size="200"
            >
              <template #image>
                <el-icon :size="60" style="margin-bottom: 15px;"><Monitor /></el-icon>
              </template>
            </el-empty>
          </div>
        </template>
      </div>

      <!-- 右侧区域 -->
      <div class="right-panel">
        <!-- 摄像头列表 -->
        <div class="camera-list">
          <div class="section-header">
            <h3>摄像头列表</h3>
            <el-button 
              type="primary" 
              link 
              @click="checkAllCamerasStatus" 
              :loading="checkingStatus">
              <el-icon><Refresh :class="{ 'rotate-icon': checkingStatus }" /></el-icon>
              {{ checkingStatus ? '检测中...' : '检测状态' }}
            </el-button>
          </div>
          <el-scrollbar>
            <div class="list-content">
              <template v-if="cameras.length > 0">
                <div
                  v-for="camera in cameras"
                  :key="camera.id"
                  class="camera-item"
                  :class="{
                    'is-active': isActiveCamera(camera.id),
                    'is-online': camera.status === 1,
                    'is-checking': checkingStatus && camera.status !== 2
                  }"
                  @click="handleCameraSelect(camera)"
                >
                  <span class="name">{{ camera.name }}</span>
                  <span class="location">{{ camera.location }}</span>
                  <span class="status" :class="{
                    'online': camera.status === 1,
                    'offline': camera.status === 0,
                    'fault': camera.status === 2,
                    'checking': checkingStatus && camera.status !== 2
                  }">
                    {{ checkingStatus && camera.status !== 2 ? '检测中...' : formatDeviceStatus(camera.status) }}
                  </span>
                </div>
              </template>
              <template v-else>
                <div class="empty-state">
                  <el-empty 
                    description="暂无摄像头"
                    :image-size="100"
                  >
                    <template #image>
                      <el-icon :size="40" style="margin-bottom: 10px;"><VideoCameraFilled /></el-icon>
                    </template>
                  </el-empty>
                </div>
              </template>
            </div>
          </el-scrollbar>
        </div>
      </div>
    </div>

    <!-- 摄像头详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="摄像头详情"
      size="400px"
      :show-close="true"
      :with-header="true"
    >
      <template v-if="activeCamera">
        <div class="camera-info">
          <div class="info-item">
            <span class="label">设备名称：</span>
            <span class="value">{{ activeCamera.name }}</span>
          </div>
          <div class="info-item">
            <span class="label">安装位置：</span>
            <span class="value">{{ activeCamera.location }}</span>
          </div>
          <div class="info-item">
            <span class="label">IP地址：</span>
            <span class="value">{{ activeCamera.ipAddress }}</span>
          </div>
          <div class="info-item">
            <span class="label">RTSP地址：</span>
            <span class="value">{{ activeCamera.rtspUrl }}</span>
          </div>
          <div class="info-item">
            <span class="label">设备状态：</span>
            <el-tag :type="getStatusType(activeCamera.status)">
              {{ formatDeviceStatus(activeCamera.status) }}
            </el-tag>
          </div>
        </div>

        <div class="fire-records">
          <div class="title">最近火灾记录</div>
          <el-timeline>
            <el-timeline-item
              v-for="record in fireRecords"
              :key="record.id"
              :type="getFireLevelType(record.level)"
              :timestamp="formatDateTime(record.eventTime)"
              :hollow="record.status === 2"
            >
              <div class="record-content">
                <div class="level">
                  火情等级：{{ formatFireLevel(record.level) }}
                </div>
                <div class="status">
                  处理状态：{{ formatStatus(record.status) }}
                </div>
                <div v-if="record.description" class="description">
                  {{ record.description }}
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { Camera } from '@/types/camera'
import type { FireEvent } from '@/types/fire'
import { getCameraList } from '@/api/camera'
import { getFireEventList, createFireEvent } from '@/api/fire'
import { formatDeviceStatus, formatFireLevel, formatStatus, formatDateTime } from '@/utils/format'
import wsClient from '@/utils/websocket'
import type { WebSocketMessage } from '@/utils/websocket'
import VideoPlayer from '@/components/VideoPlayer/index.vue'
import fileRequest from '@/api/file_request'
import { Picture } from '@element-plus/icons-vue'

const router = useRouter()

// 布局方式（1/4/9宫格）
const layout = ref(4)
// 摄像头列表
const cameras = ref<Camera[]>([])
// 当前显示的摄像头列表
const displayCameras = ref<Camera[]>([])
// 当前选中的摄像头
const activeCamera = ref<Camera>()
// 火灾记录列表
const fireRecords = ref<FireEvent[]>([])
// 抽屉可见性
const drawerVisible = ref(false)
// 加载状态
const loading = ref(false)
// 检测状态加载中
const checkingStatus = ref(false)
// 当前显示的消息框
let currentMessageBox: Promise<any> | null = null

// 获取摄像头列表
const fetchCameras = async () => {
  if (loading.value) return // 防止重复调用
  
  try {
    loading.value = true
    console.log('开始获取摄像头列表')
    const res = await getCameraList({
      current: 1,
      size: 100, // 获取更多摄像头
    })
    console.log('获取摄像头列表成功:', res)
    cameras.value = res.records
    // 初始化显示的摄像头
    updateDisplayCameras()
  } catch (error) {
    console.error('获取摄像头列表失败:', error)
    return // 如果获取列表失败，直接返回
  } finally {
    loading.value = false
  }
}

// 更新显示的摄像头列表
const updateDisplayCameras = () => {
  // 过滤掉离线的摄像头
  const oldDisplayCameras = displayCameras.value.slice()
  displayCameras.value = displayCameras.value.filter(camera => {
    const currentCamera = cameras.value.find(c => c.id === camera.id)
    return currentCamera && currentCamera.status === 1
  }).slice(0, layout.value)

  // 检查是否有摄像头被移除，确保停止其视频流
  oldDisplayCameras.forEach(camera => {
    if (!displayCameras.value.some(c => c.id === camera.id)) {
      wsClient.send({
        type: 'stop_stream',
        data: {
          cameraId: camera.id
        }
      })
    }
  })
}

// 检查摄像头是否在显示列表中（即是否激活）
const isActiveCamera = (cameraId: number) => {
  return displayCameras.value.some(camera => camera.id === cameraId)
}

// 检查所有摄像头状态
const checkAllCamerasStatus = async () => {
  if (loading.value || checkingStatus.value) return // 如果正在加载中，直接返回
  
  loading.value = true
  checkingStatus.value = true
  
  try {
    // 显示正在检测的提示
    ElMessage({
      message: '正在检测所有摄像头状态，请稍候...',
      type: 'info',
      duration: 2000
    })
    
    // 清除所有非故障摄像头的状态
    cameras.value.forEach(camera => {
      if (camera.status !== 2) {
        camera.status = 0
      }
    })
    
    // 串行检查每个摄像头的状态，跳过故障状态的设备
    for (const camera of cameras.value) {
      // 跳过故障状态的设备
      if (camera.status === 2) {
        continue
      }
      
      console.log('检查摄像头状态:', camera.name)
      
      // 发送检测请求
      wsClient.send({
        type: 'check_camera',
        data: {
          cameraId: camera.id,
          rtspUrl: camera.rtspUrl
        }
      })
      
      // 等待检测完成
      await new Promise<void>((resolve) => {
        // 创建一个超时检测
        const timeoutId = setTimeout(() => {
          console.log('检测超时:', camera.name)
          resolve()
        }, 3000) // 给每个摄像头3秒的检测时间
        
        // 创建一个一次性的消息处理器
        const handler = (message: WebSocketMessage) => {
          if (message.type === 'camera_status' && message.data.cameraId === camera.id) {
            clearTimeout(timeoutId) // 清除超时定时器
            wsClient.removeMessageHandler(handler) // 移除这个临时处理器
            resolve()
          }
        }
        
        wsClient.addMessageHandler(handler)
      })
      
      // 检测完成后等待一小段时间再检测下一个，避免并发
      await new Promise(resolve => setTimeout(resolve, 500))
    }
    
    // 检测完成后显示提示
    ElMessage({
      message: '摄像头状态检测完成',
      type: 'success',
      duration: 2000
    })
  } catch (error) {
    console.error('检查摄像头状态失败:', error)
    ElMessage.error('检查摄像头状态失败')
  } finally {
    loading.value = false
    checkingStatus.value = false
  }
}

// 监听布局变化
watch(() => layout.value, () => {
  // 更新显示的摄像头列表
  updateDisplayCameras()
})

// 获取火灾记录
const fetchFireRecords = async (cameraId: number) => {
  try {
    const res = await getFireEventList({
      current: 1,
      size: 5,
      cameraId,
    })
    fireRecords.value = res.records
  } catch (error) {
    console.error('获取火灾记录失败:', error)
  }
}

// 处理摄像头点击
const handleCameraClick = (camera: Camera) => {
  activeCamera.value = camera
  drawerVisible.value = true
  fetchFireRecords(camera.id)
}

// 处理WebSocket消息
const handleWebSocketMessage = (message: WebSocketMessage) => {
  const { type, data } = message

  switch (type) {
    case 'fire_detected':
      // 更新摄像头的火灾检测状态
      const cameraIndex = cameras.value.findIndex(c => c.id === data.cameraId)
      if (cameraIndex !== -1) {
        const camera = cameras.value[cameraIndex]
        // 检查是否检测到火情或烟雾
        if (data.has_fire || data.has_smoke) {
          // 只有在之前没有火情时才创建事件
          if (!camera.fireDetected) {
            camera.fireDetected = true
            
            // 保存火灾现场图片
            if (data.frame) {
              // 将Base64图片转换为Blob
              const byteString = atob(data.frame.split(',')[1])
              const mimeString = data.frame.split(',')[0].split(':')[1].split(';')[0]
              const ab = new ArrayBuffer(byteString.length)
              const ia = new Uint8Array(ab)
              for (let i = 0; i < byteString.length; i++) {
                ia[i] = byteString.charCodeAt(i)
              }
              const blob = new Blob([ab], { type: mimeString })
              const file = new File([blob], `fire_${Date.now()}.jpg`, { type: 'image/jpeg' })

              // 上传图片到文件服务器
              fileRequest.upload('fire-images', file)
                .then((imageUrl: string) => {
                  // 创建火灾事件记录
                  createFireEvent({
                    cameraId: data.cameraId,
                    eventTime: new Date().toISOString(),
                    location: camera.location,
                    level: data.level || 1,
                    imageUrl: imageUrl, // 使用上传后的图片URL
                    status: 0, // 待处理
                    description: `火灾置信度：${((data.fire_confidence || 0) * 100).toFixed(1)}%，烟雾置信度：${((data.smoke_confidence || 0) * 100).toFixed(1)}%`
                  }).catch((error: Error) => {
                    console.error('创建火灾事件失败:', error)
                    ElMessage.error('创建火灾事件失败')
                  })
                })
                .catch((error: Error) => {
                  console.error('上传火灾现场图片失败:', error)
                  ElMessage.error('上传火灾现场图片失败')
                })
            } else {
              // 如果没有图片，直接创建火灾事件
              createFireEvent({
                cameraId: data.cameraId,
                eventTime: new Date().toISOString(),
                location: camera.location,
                level: data.level || 1,
                imageUrl: '', // 没有图片
                status: 0,
                description: `火灾置信度：${((data.fire_confidence || 0) * 100).toFixed(1)}%，烟雾置信度：${((data.smoke_confidence || 0) * 100).toFixed(1)}%`
              }).catch((error: Error) => {
                console.error('创建火灾事件失败:', error)
                ElMessage.error('创建火灾事件失败')
              })
            }
          }
          
          // 如果是当前选中的摄像头，刷新火灾记录
          if (activeCamera.value?.id === data.cameraId) {
            fetchFireRecords(data.cameraId)
          }
        } else {
          // 如果没有检测到火情和烟雾，清除火灾检测状态
          camera.fireDetected = false
        }
      }
      break

    case 'camera_status':
      // 更新摄像头状态
      const targetCamera = cameras.value.find(c => c.id === data.cameraId)
      if (targetCamera) {
        const oldStatus = targetCamera.status
        targetCamera.status = data.status || 0
        
        // 只在状态真正发生变化时才显示消息
        if (oldStatus !== targetCamera.status) {
          const statusText = formatDeviceStatus(targetCamera.status)
          const messageType = targetCamera.status === 1 ? 'success' : targetCamera.status === 2 ? 'warning' : 'error'
          
          // 如果摄像头离线或故障，从显示列表中移除
          if (targetCamera.status === 0 || targetCamera.status === 2) {
            targetCamera.streaming = false
            displayCameras.value = displayCameras.value.filter(c => c.id !== data.cameraId)
            // 停止该摄像头的流
            wsClient.send({
              type: 'stop_stream',
              data: {
                cameraId: data.cameraId
              }
            })
          }
          
          ElMessage({
            type: messageType,
            message: '摄像头 ' + targetCamera.name + ' ' + statusText
          })
        }
      }
      break

    case 'stream_stopped':
      // 找到对应的摄像头
      const stoppedCamera = cameras.value.find(c => c.id === data.cameraId)
      if (stoppedCamera) {
        stoppedCamera.streaming = false
      }
      break;
  }
}

// 获取火情等级类型
const getFireLevelType = (level: number): 'success' | 'warning' | 'info' | 'danger' | 'primary' => {
  switch (level) {
    case 0:
      return 'info'    // 未检测到
    case 1:
      return 'primary' // 可疑火情
    case 2:
      return 'success' // 轻微火情
    case 3:
      return 'warning' // 中等火情
    case 4:
      return 'danger'  // 严重火情
    case 5:
      return 'danger'  // 特别严重
    default:
      return 'info'    // 默认
  }
}

// 获取状态类型
const getStatusType = (status: number): 'success' | 'warning' | 'info' | 'danger' | 'primary' => {
  const types = ['danger', 'success', 'warning'] as const
  return types[status] as 'success' | 'warning' | 'info' | 'danger' | 'primary'
}

// 启动视频流
const startStream = (camera: Camera) => {
  console.log('启动视频流:', camera.id, camera.rtspUrl)
  try {
    // 添加一个标记，防止重复启动
    if (camera.streaming) {
      console.log('视频流已经在运行中:', camera.id)
      return
    }
    
    camera.streaming = true
    wsClient.send({
      type: 'start_stream',
      data: {
        cameraId: camera.id,
        rtspUrl: camera.rtspUrl
      }
    })
  } catch (error) {
    console.error('启动视频流失败:', error)
    camera.streaming = false
    ElMessage.error('启动视频流失败，请稍后重试')
  }
}

// 处理摄像头选择
const handleCameraSelect = (camera: Camera) => {
  // 如果是故障状态，直接提示不可用
  if (camera.status === 2) {
    ElMessage.warning('该摄像头处于故障状态，暂不可用')
    return
  }
  
  if (camera.status !== 1) {
    ElMessage.warning('该摄像头当前不可用')
    return
  }

  // 检查WebSocket连接状态
  if (!wsClient.isConnected()) {
    // 尝试重置连接
    wsClient.resetConnectionState()
    ElMessage.warning('正在重新连接服务器，请几秒后再试')
    return
  }

  // 设置当前活跃摄像头（用于关键帧显示和抽屉面板）
  activeCamera.value = camera
  
  // 处理显示列表中的摄像头
  if (isActiveCamera(camera.id)) {
    // 如果已经在显示，则从显示列表中移除
    displayCameras.value = displayCameras.value.filter(c => c.id !== camera.id)
    // 停止该摄像头的流
    wsClient.send({
      type: 'stop_stream',
      data: {
        cameraId: camera.id
      }
    })
  } else {
    // 如果未显示且显示列表未满，则添加到显示列表
    if (displayCameras.value.length < layout.value) {
      // 先启动视频流
      startStream(camera)
      // 启动成功后再添加到显示列表
      displayCameras.value.push(camera)
    } else {
      // 如果显示列表已满，替换最早添加的摄像头
      const removedCamera = displayCameras.value.shift()
      if (removedCamera) {
        // 停止被移除摄像头的流
        wsClient.send({
          type: 'stop_stream',
          data: {
            cameraId: removedCamera.id
          }
        })
      }
      // 启动新摄像头的流并添加到显示列表
      startStream(camera)
      displayCameras.value.push(camera)
      ElMessage.info(`已达到${layout.value}个摄像头上限，自动替换了最早添加的摄像头`)
    }
  }
}

onMounted(() => {
  // 添加WebSocket消息处理器
  wsClient.addMessageHandler(handleWebSocketMessage)
  // 确保WebSocket连接状态正确，如果需要则重置连接
  wsClient.resetConnectionState()
  // 获取摄像头列表
  fetchCameras()
})

onBeforeUnmount(() => {
  // 移除WebSocket消息处理器
  wsClient.removeMessageHandler(handleWebSocketMessage)
  // 停止所有视频流
  displayCameras.value.forEach(camera => {
    wsClient.send({
      type: 'stop_stream',
      data: {
        cameraId: camera.id
      }
    })
  })
  // 关闭WebSocket连接
  wsClient.close()
})
</script>

<style lang="scss" scoped>
.monitor {
  height: 100%;
  padding: 20px;
  display: flex;
  flex-direction: column;
  background-color: var(--el-bg-color);

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;

    .right {
      display: flex;
      gap: 10px;
    }
  }

  .monitor-container {
    flex: 1;
    display: flex;
    gap: 20px;
    overflow: hidden;

    .main-video {
      flex: 1;
      background-color: var(--el-bg-color-overlay);
      border-radius: 8px;
      overflow: hidden;
      position: relative;
      min-height: 600px;

      .video-grid {
        width: 100%;
        height: 100%;
        display: grid;
        gap: 10px;
        padding: 10px;
        box-sizing: border-box;

        &.grid-1 {
          grid-template-columns: 1fr;
          grid-template-rows: 1fr;
        }

        &.grid-4 {
          grid-template-columns: repeat(2, 1fr);
          grid-template-rows: repeat(2, 1fr);
        }

        &.grid-9 {
          grid-template-columns: repeat(3, 1fr);
          grid-template-rows: repeat(3, 1fr);
        }
      }

      .video-item {
        width: 100%;
        height: 100%;
        min-height: 200px;
        overflow: hidden;
        border-radius: 4px;
        background-color: var(--el-bg-color);
      }

      .empty-state {
        height: 100%;
        display: flex;
        align-items: center;
        justify-content: center;
        padding: 20px;
      }
    }

    .right-panel {
      width: 400px;
      display: flex;
      flex-direction: column;
      gap: 20px;

      .section-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 15px;

        h3 {
          margin: 0;
          font-size: 16px;
          color: var(--el-text-color-primary);
        }
      }

      .camera-list {
        flex: 1;
        background-color: var(--el-bg-color-overlay);
        border-radius: 8px;
        display: flex;
        flex-direction: column;
        min-height: 300px;

        .list-content {
          padding: 10px;
          flex: 1;

          .camera-item {
            padding: 10px;
            border-radius: 4px;
            cursor: pointer;
            transition: all 0.3s;
            display: flex;
            flex-direction: column;
            gap: 5px;

            &:hover {
              background-color: var(--el-fill-color-light);
            }

            &.is-active {
              background-color: var(--el-color-primary-light-9);
            }

            &.is-checking {
              background-color: var(--el-color-info-light-9);
              animation: pulse 1.5s infinite;
            }

            .name {
              font-weight: bold;
              color: var(--el-text-color-primary);
            }

            .location {
              font-size: 12px;
              color: var(--el-text-color-secondary);
            }

            .status {
              font-size: 12px;
              padding: 2px 6px;
              border-radius: 4px;
              align-self: flex-start;

              &.online {
                background-color: var(--el-color-success-light-8);
                color: var(--el-color-success);
              }

              &.offline {
                background-color: var(--el-color-info-light-8);
                color: var(--el-color-info);
              }

              &.fault {
                background-color: var(--el-color-warning-light-8);
                color: var(--el-color-warning);
              }

              &.checking {
                background-color: var(--el-color-info-light-8);
                color: var(--el-color-info);
              }
            }
          }
        }
      }
    }
  }
}

.camera-info {
  margin-bottom: 30px;

  .info-item {
    margin-bottom: 15px;

    .label {
      color: var(--el-text-color-secondary);
      margin-right: 10px;
    }

    .value {
      color: var(--el-text-color-primary);
    }
  }
}

.fire-records {
  .title {
    font-size: 16px;
    font-weight: bold;
    margin-bottom: 20px;
    color: var(--el-text-color-primary);
  }

  .record-content {
    .level,
    .status {
      margin-bottom: 5px;
    }

    .description {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }
}

.empty-state {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  
  :deep(.el-empty) {
    padding: 40px;
    
    .el-icon {
      color: var(--el-text-color-secondary);
    }
    
    .el-empty__description {
      margin-top: 10px;
      color: var(--el-text-color-secondary);
    }
  }
}

@media (max-width: 1200px) {
  .monitor-container {
    flex-direction: column;

    .main-video {
      min-height: 400px;
    }

    .right-panel {
      width: 100%;
      flex-direction: row;
      gap: 20px;

      .camera-list {
        flex: 1;
        min-height: 300px;
      }
    }
  }
}

@media (max-width: 768px) {
  .monitor-container {
    .right-panel {
      flex-direction: column;
    }
  }
}

// 旋转动画
@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

// 脉冲动画
@keyframes pulse {
  0% {
    opacity: 1;
  }
  50% {
    opacity: 0.7;
  }
  100% {
    opacity: 1;
  }
}

.rotate-icon {
  animation: rotate 1.5s linear infinite;
  display: inline-block;
}
</style> 