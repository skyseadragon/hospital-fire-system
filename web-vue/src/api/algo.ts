import algoRequest from './algo_request'

/**
 * 获取服务状态
 */
export function getAlgoStatus() {
  return algoRequest.get('/status')
}

/**
 * 图片火灾检测
 * @param file 图片文件
 */
export function detectImage(file: File) {
  const formData = new FormData()
  formData.append('image', file)
  return algoRequest.post('/detect/image', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 启动视频流火灾检测
 * @param rtspUrl RTSP视频流地址
 */
export function startVideoDetection(rtspUrl: string) {
  return algoRequest.post('/detect/video', {
    rtsp_url: rtspUrl
  })
}

/**
 * 获取视频检测结果
 * @param taskId 任务ID
 */
export function getVideoDetectionResult(taskId: string) {
  return algoRequest.get('/detect/video/result', {
    params: { task_id: taskId }
  })
}

/**
 * 停止视频流火灾检测
 * @param taskId 任务ID
 */
export function stopVideoDetection(taskId: string) {
  return algoRequest.post('/detect/video/stop', {
    task_id: taskId
  })
} 