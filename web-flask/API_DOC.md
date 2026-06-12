# 火灾检测算法服务API文档

## 基础信息
- 基础路径: `http://localhost:5000`
- 响应格式: 
```json
{
    "code": 200,      // 状态码
    "msg": "success", // 提示信息
    "data": {}        // 返回数据
}
```

## API列表

### 1. 图片火灾检测
- 请求路径：`/api/detect/image`
- 请求方法：`POST`
- 请求参数：
  - Content-Type: `multipart/form-data`
  - 参数：
    ```json
    {
        "image": File  // 图片文件
    }
    ```
- 响应数据：
  ```json
  {
      "code": 200,
      "msg": "success",
      "data": {
          "has_fire": true,           // 是否检测到火灾
          "has_smoke": true,          // 是否检测到烟雾
          "fire_confidence": 0.95,    // 火灾检测置信度
          "smoke_confidence": 0.90,    // 烟雾检测置信度
          "fire_bbox": [x1, y1, x2, y2], // 火灾区域坐标 [左上x, 左上y, 右下x, 右下y]
          "smoke_bbox": [x1, y1, x2, y2] // 烟雾区域坐标 [左上x, 左上y, 右下x, 右下y]
      }
  }
  ```

### 2. 视频流火灾检测
- 请求路径：`/api/detect/video`
- 请求方法：`POST`
- 请求参数：
  ```json
  {
      "rtsp_url": "rtsp://xxx"  // 视频流地址
  }
  ```
- 响应数据：
  ```json
  {
      "code": 200,
      "msg": "success",
      "data": {
          "task_id": "xxx",     // 检测任务ID
          "status": "running"   // 任务状态：running/stopped/error
      }
  }
  ```

### 3. 获取视频检测结果
- 请求路径：`/api/detect/video/result`
- 请求方法：`GET`
- 请求参数：
  - Query参数：
    ```
    task_id=xxx  // 检测任务ID
    ```
- 响应数据：
  ```json
  {
      "code": 200,
      "msg": "success",
      "data": {
          "status": "running",         // 任务状态：running/stopped/error
          "has_fire": true,           // 是否检测到火灾
          "has_smoke": true,          // 是否检测到烟雾
          "fire_confidence": 0.95,    // 火灾检测置信度
          "smoke_confidence": 0.90,    // 烟雾检测置信度
          "fire_bbox": [x1, y1, x2, y2], // 火灾区域坐标
          "smoke_bbox": [x1, y1, x2, y2]  // 烟雾区域坐标
      }
  }
  ```

### 4. 停止视频检测
- 请求路径：`/api/detect/video/stop`
- 请求方法：`POST`
- 请求参数：
  ```json
  {
      "task_id": "xxx"  // 检测任务ID
  }
  ```
- 响应数据：
  ```json
  {
      "code": 200,
      "msg": "success",
      "data": {
          "status": "stopped"  // 任务状态
      }
  }
  ```

### 5. 获取服务状态
- 请求路径：`/api/status`
- 请求方法：`GET`
- 响应数据：
  ```json
  {
      "code": 200,
      "msg": "success",
      "data": {
          "status": "running",     // 服务状态
          "model_loaded": true     // 模型是否加载
      }
  }
  ```

## 错误码说明
- 200: 成功
- 400: 请求参数错误
  - 未找到图片文件
  - 未选择文件
  - 不支持的文件类型
  - 缺少rtsp_url参数
  - 无效的视频流URL
  - 无效的task_id
  - 已达到最大任务数量
- 500: 服务器错误
  - 检测失败
  - 模型加载失败 