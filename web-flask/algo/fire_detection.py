"""
火灾检测算法模块
"""
from ultralytics import YOLO  # 使用Ultralytics库的YOLO模型
import cv2
import numpy as np
from typing import Tuple, List, Optional, Dict
import os
import time  # 添加time模块
from config import (
    YOLO_WEIGHTS_PATH,  # 添加YOLO模型权重路径配置
    CONFIDENCE_THRESHOLD, 
    MAX_FRAME_SIZE, 
    TEMP_DIR,
    MAX_SCALE_FACTOR,  # 添加最大缩放因子
    ENABLE_GPU  # 添加GPU启用配置
)
import traceback

class FireDetector:
    def __init__(self):
        """初始化火灾检测器"""
        self.model = None
        self.device = 'cpu'  # 默认使用CPU
        self.last_error_time = 0  # 上次错误时间
        self.error_count = 0  # 错误计数
        self._load_model()

    def _load_model(self) -> None:
        """加载YOLO模型"""
        try:
            # 检查是否有可用的GPU
            import torch
            self.device = 'cuda' if torch.cuda.is_available() and ENABLE_GPU else 'cpu'
            print(f"使用设备: {self.device}")
            
            # 加载YOLOv8模型
            self.model = YOLO(YOLO_WEIGHTS_PATH)
            
            print("模型加载成功")
            
            # 模型预热
            self._warmup_model()
            
        except Exception as e:
            print(f"模型加载失败: {str(e)}")
            traceback.print_exc()  # 打印完整异常堆栈
            self.model = None
    
    def _warmup_model(self) -> None:
        """模型预热，独立函数方便异常处理"""
        try:
            print("开始模型预热...")
            warmup_image = np.zeros((640, 480, 3), dtype=np.uint8)  # 创建一个空白图像
            temp_filename = os.path.join(TEMP_DIR, "warmup.jpg")
            cv2.imwrite(temp_filename, warmup_image)
            
            # 进行3次预热推理
            for i in range(3):
                _ = self.model(temp_filename)
            
            print("模型预热完成")
            
            # 预热后尝试清理内存
            import gc
            gc.collect()
            import torch
            if torch.cuda.is_available():
                torch.cuda.empty_cache()
                
        except Exception as e:
            print(f"模型预热失败: {str(e)}")
            traceback.print_exc()
        finally:
            # 确保临时文件被删除
            if os.path.exists(temp_filename):
                try:
                    os.remove(temp_filename)
                except Exception as e:
                    print(f"删除临时文件失败: {str(e)}")

    def detect_image(self, image: np.ndarray) -> Dict:
        """
        检测图片中的火灾和烟雾
        Args:
            image: OpenCV格式的图片(BGR)
        Returns:
            Dict: 检测结果
        """
        # 开始计时
        start_time = time.time()
        
        # 检查模型是否加载成功
        if self.model is None:
            # 如果最后一次尝试重新加载时间超过60秒，尝试重新加载
            current_time = time.time()
            if current_time - self.last_error_time > 60:
                print("模型未加载，尝试重新加载...")
                self._load_model()
                self.last_error_time = current_time
                
            # 如果模型仍未加载成功，返回空结果
            if self.model is None:
                return {
                    "has_fire": False,
                    "has_smoke": False,
                    "fire_confidence": 0.0,
                    "smoke_confidence": 0.0,
                    "fire_bbox": None,
                    "smoke_bbox": None,
                    "level": 0,
                    "process_time": time.time() - start_time
                }

        # 检查输入图像是否有效
        if image is None or image.size == 0 or len(image.shape) != 3:
            print(f"无效的输入图像: shape={image.shape if image is not None else 'None'}")
            return {
                "has_fire": False,
                "has_smoke": False,
                "fire_confidence": 0.0,
                "smoke_confidence": 0.0,
                "fire_bbox": None,
                "smoke_bbox": None,
                "level": 0,
                "process_time": time.time() - start_time
            }

        try:
            # 图像预处理
            h, w = image.shape[:2]
            target_w, target_h = MAX_FRAME_SIZE
            
            # 计算缩放比例，确保图像不小于目标尺寸
            if h < target_h or w < target_w:
                # 如果图像小于目标尺寸，放大到目标尺寸
                scale = max(target_h/h, target_w/w)
                new_h, new_w = int(h * scale), int(w * scale)
                image = cv2.resize(image, (new_w, new_h))
                print(f"图像已放大: {w}x{h} -> {new_w}x{new_h}")
            elif h > target_h * MAX_SCALE_FACTOR or w > target_w * MAX_SCALE_FACTOR:  # 使用MAX_SCALE_FACTOR
                # 如果图像太大，则缩小
                scale = min(target_h * MAX_SCALE_FACTOR/h, target_w * MAX_SCALE_FACTOR/w)
                new_h, new_w = int(h * scale), int(w * scale)
                image = cv2.resize(image, (new_w, new_h))
                print(f"图像已缩小: {w}x{h} -> {new_w}x{new_h}")

            # 直接使用YOLOv8进行推理
            results = self.model(image)
            
            # 初始化结果
            best_fire = {"conf": 0.0, "bbox": None}
            best_smoke = {"conf": 0.0, "bbox": None}
            
            # 存储所有火灾和烟雾的检测框
            fire_detections = []
            smoke_detections = []
            
            # 处理检测结果
            for result in results:
                boxes = result.boxes
                for box in boxes:
                    cls_id = int(box.cls.item())
                    conf = float(box.conf.item())
                    # 获取边界框坐标 [x1, y1, x2, y2]
                    bbox = box.xyxy.tolist()[0]
                    
                    # 火灾为类别1，烟雾为类别0（根据实际模型调整）
                    if cls_id == 1:  # 火灾
                        fire_detections.append({"conf": conf, "bbox": bbox})
                        if conf > best_fire["conf"]:
                            best_fire["conf"] = conf
                            best_fire["bbox"] = bbox
                    elif cls_id == 0:  # 烟雾
                        smoke_detections.append({"conf": conf, "bbox": bbox})
                        if conf > best_smoke["conf"]:
                            best_smoke["conf"] = conf
                            best_smoke["bbox"] = bbox

            # 根据置信度判断火灾等级
            fire_level = 0
            smoke_level = 0
            # 有没有火灾/烟雾仍然使用最高置信度与阈值比较
            has_fire = best_fire["conf"] > CONFIDENCE_THRESHOLD
            has_smoke = best_smoke["conf"] > CONFIDENCE_THRESHOLD

            # 火灾等级判断
            if best_fire["conf"] > 0:
                if best_fire["conf"] > 0.9:
                    fire_level = 5  # 特别严重
                elif best_fire["conf"] > 0.8:
                    fire_level = 4  # 严重
                elif best_fire["conf"] > 0.7:
                    fire_level = 3  # 中等
                elif best_fire["conf"] > 0.6:
                    fire_level = 2  # 轻微
                else:
                    fire_level = 1  # 可疑，包括所有小于0.6的情况
                    
            # 烟雾等级判断
            if best_smoke["conf"] > 0:
                if best_smoke["conf"] > 0.9:
                    smoke_level = 5  # 特别严重
                elif best_smoke["conf"] > 0.8:
                    smoke_level = 4  # 严重
                elif best_smoke["conf"] > 0.7:
                    smoke_level = 3  # 中等
                elif best_smoke["conf"] > 0.6:
                    smoke_level = 2  # 轻微
                else:
                    smoke_level = 1  # 可疑，包括所有小于0.6的情况
                    
            # 取火灾和烟雾等级的最高值作为总体等级
            overall_level = max(fire_level, smoke_level)

            # 计算处理时间
            process_time = time.time() - start_time
            print(f"检测耗时: {process_time:.3f}秒")
            
            # 成功处理后重置错误计数
            self.error_count = 0

            # 返回检测结果
            return {
                "has_fire": has_fire,  # bool
                "has_smoke": has_smoke, # bool
                "fire_confidence": best_fire["conf"],  # float
                "smoke_confidence": best_smoke["conf"],  # float
                "fire_bbox": best_fire["bbox"] if best_fire["bbox"] else None,  # list[float, float, float, float]
                "smoke_bbox": best_smoke["bbox"] if best_smoke["bbox"] else None,  # list[float, float, float, float]
                "level": overall_level,  # 总体等级
                "fire_level": fire_level,  # 火灾等级
                "smoke_level": smoke_level,  # 烟雾等级
                "fire_detections": fire_detections,  # 所有火灾检测框
                "smoke_detections": smoke_detections,  # 所有烟雾检测框
                "process_time": process_time  # 添加处理时间到返回结果中
            }
            
        except Exception as e:
            print(f"检测失败: {str(e)}")
            traceback.print_exc()  # 打印完整异常堆栈
            
            # 记录当前错误时间
            self.last_error_time = time.time()
            self.error_count += 1
            
            # 如果连续错误超过阈值，尝试重新加载模型
            if self.error_count >= 5:
                print("连续多次检测失败，尝试重新加载模型")
                try:
                    # 清理资源
                    self.model = None
                    import gc
                    gc.collect()
                    import torch
                    if torch.cuda.is_available():
                        torch.cuda.empty_cache()
                    # 重新加载模型
                    self._load_model()
                    self.error_count = 0
                except Exception as reload_error:
                    print(f"重新加载模型失败: {str(reload_error)}")
            
            # 返回默认结果
            return {
                "has_fire": False,
                "has_smoke": False,
                "fire_confidence": 0.0,
                "smoke_confidence": 0.0,
                "fire_bbox": None,
                "smoke_bbox": None,
                "level": 0,
                "fire_level": 0,
                "smoke_level": 0,
                "fire_detections": [],
                "smoke_detections": [],
                "process_time": time.time() - start_time  # 即使失败也返回处理时间
            }

    def detect_frame(self, frame: np.ndarray) -> Tuple[bool, bool, float, float, Optional[List[float]], Optional[List[float]], float]:
        """
        检测视频帧中的火灾和烟雾
        Args:
            frame: OpenCV格式的视频帧(BGR)
        Returns:
            Tuple: (是否有火灾, 是否有烟雾, 火灾置信度, 烟雾置信度, 火灾边界框, 烟雾边界框, 处理时间)
        """
        result = self.detect_image(frame)
        return (
            result["has_fire"],
            result["has_smoke"],
            result["fire_confidence"],
            result["smoke_confidence"],
            result["fire_bbox"],
            result["smoke_bbox"],
            result["process_time"]
        )

    @property
    def is_ready(self) -> bool:
        """检查模型是否已加载"""
        return self.model is not None

# 创建全局检测器实例
detector = FireDetector() 