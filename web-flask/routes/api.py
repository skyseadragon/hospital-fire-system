"""
API路由模块
"""
from flask import Blueprint, request, jsonify
import cv2
import numpy as np
import os
import uuid
from threading import Thread
import time
import re
from algo.fire_detection import detector
from algo.utils import save_upload_file, read_image_file, VideoStream
from config import FRAME_INTERVAL, MAX_TASKS

# 创建蓝图
api = Blueprint('api', __name__)

# 存储视频流任务
video_tasks = {}

def create_response(code: int = 200, msg: str = "success", data: dict = None) -> dict:
    """创建统一的响应格式"""
    return {
        "code": code,
        "msg": msg,
        "data": data if data is not None else {}
    }

def is_valid_url(url: str) -> bool:
    """验证URL是否有效"""
    # 检查URL格式
    url_pattern = r'^(rtsp|http|https):\/\/[^\s\/$.?#].[^\s]*$'
    if not re.match(url_pattern, url):
        return False
    return True

@api.route('/detect/image', methods=['POST'])
def detect_image():
    """图片火灾检测"""
    # 检查是否有文件
    if 'image' not in request.files:
        return jsonify(create_response(400, "未找到图片文件"))
        
    file = request.files['image']
    if file.filename == '':
        return jsonify(create_response(400, "未选择文件"))
        
    # 保存文件
    filepath = save_upload_file(file)
    if filepath is None:
        return jsonify(create_response(400, "不支持的文件类型"))
        
    try:
        # 读取图片
        image = read_image_file(filepath)
        if image is None:
            raise ValueError("无法读取图片")
            
        # 执行检测
        result = detector.detect_image(image)
        
        # 删除临时文件
        os.remove(filepath)
        
        return jsonify(create_response(data=result))
        
    except Exception as e:
        if os.path.exists(filepath):
            os.remove(filepath)
        return jsonify(create_response(500, f"检测失败: {str(e)}"))

def process_video_stream(task_id: str, url: str):
    """处理视频流的后台任务"""
    stream = VideoStream(url)
    if not stream.start():
        video_tasks[task_id]["status"] = "error"
        return
        
    while video_tasks[task_id]["status"] == "running":
        # 读取帧
        ret, frame = stream.read_frame()
        if not ret:
            break
            
        # 执行检测
        has_fire, has_smoke, fire_conf, smoke_conf, fire_bbox, smoke_bbox = detector.detect_frame(frame)
        
        # 更新任务状态
        video_tasks[task_id].update({
            "has_fire": has_fire,
            "has_smoke": has_smoke,
            "fire_confidence": fire_conf,
            "smoke_confidence": smoke_conf,
            "fire_bbox": fire_bbox,
            "smoke_bbox": smoke_bbox
        })
        
        # 等待下一次检测
        time.sleep(FRAME_INTERVAL)
        
    stream.stop()
    if task_id in video_tasks:
        video_tasks[task_id]["status"] = "stopped"

@api.route('/detect/video', methods=['POST'])
def detect_video():
    """视频流火灾检测"""
    # 检查参数
    data = request.get_json()
    if not data or 'rtsp_url' not in data:
        return jsonify(create_response(400, "缺少rtsp_url参数"))
        
    # 验证URL格式
    if not is_valid_url(data['rtsp_url']):
        return jsonify(create_response(400, "无效的视频流URL"))
        
    # 检查任务数量
    if len(video_tasks) >= MAX_TASKS:
        return jsonify(create_response(400, "已达到最大任务数量"))
        
    # 创建任务
    task_id = str(uuid.uuid4())
    video_tasks[task_id] = {
        "status": "running",
        "has_fire": False,
        "has_smoke": False,
        "fire_confidence": 0.0,
        "smoke_confidence": 0.0,
        "fire_bbox": None,
        "smoke_bbox": None
    }
    
    # 启动后台任务
    Thread(target=process_video_stream, args=(task_id, data['rtsp_url'])).start()
    
    return jsonify(create_response(data={
        "task_id": task_id,
        "status": "running"
    }))

@api.route('/detect/video/result', methods=['GET'])
def get_video_result():
    """获取视频检测结果"""
    task_id = request.args.get('task_id')
    if not task_id or task_id not in video_tasks:
        return jsonify(create_response(400, "无效的task_id"))
        
    return jsonify(create_response(data=video_tasks[task_id]))

@api.route('/detect/video/stop', methods=['POST'])
def stop_video():
    """停止视频检测"""
    data = request.get_json()
    if not data or 'task_id' not in data:
        return jsonify(create_response(400, "缺少task_id参数"))
        
    task_id = data['task_id']
    if task_id not in video_tasks:
        return jsonify(create_response(400, "无效的task_id"))
        
    # 停止任务
    video_tasks[task_id]["status"] = "stopped"
    
    return jsonify(create_response(data={
        "status": "stopped"
    }))

@api.route('/status', methods=['GET'])
def get_status():
    """获取服务状态"""
    return jsonify(create_response(data={
        "status": "running",
        "model_loaded": detector.is_ready
    })) 