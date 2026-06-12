<template>
  <div class="inspection">
    <!-- 工具栏 -->
    <table-toolbar create-text="新增检查" :loading="loading" @create="handleCreate" @refresh="getList" />

    <!-- 搜索表单 -->
    <el-form :model="queryParams" inline class="search-form">
      <el-form-item label="检查位置">
        <el-input v-model="queryParams.location" placeholder="请输入检查位置" clearable />
      </el-form-item>
      <el-form-item label="检查状态">
        <el-select v-model="queryParams.status" placeholder="请选择检查状态" clearable class="form-select">
          <el-option :value="0" label="异常" />
          <el-option :value="1" label="正常" />
        </el-select>
      </el-form-item>
      <el-form-item label="检查时间">
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          value-format="YYYY-MM-DDTHH:mm:ss"
          :default-time="[
            new Date(2000, 1, 1, 0, 0, 0),
            new Date(2000, 1, 1, 23, 59, 59),
          ]"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleQuery">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="handleReset">
          <el-icon><Refresh /></el-icon>
          重置
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="list" border stripe>
      <el-table-column type="index" label="序号" width="60" align="center" />
      <el-table-column prop="inspectorName" label="检查人" width="120" show-overflow-tooltip />
      <el-table-column prop="location" label="检查位置" min-width="120" show-overflow-tooltip />
      <el-table-column prop="result" label="检查结果" min-width="200" show-overflow-tooltip />
      <el-table-column prop="status" label="检查状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '正常' : '异常' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="inspectionTime" label="检查时间" width="180" align="center">
        <template #default="{ row }">
          {{ formatDateTime(row.inspectionTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleDetail(row)">
            <el-icon><View /></el-icon>
            详情
          </el-button>
          <el-button link type="primary" @click="handleUpdate(row)">
            <el-icon><Edit /></el-icon>
            编辑
          </el-button>
          <el-button link type="danger" @click="handleDelete(row)">
            <el-icon><Delete /></el-icon>
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <pagination
      v-model:current="queryParams.current"
      v-model:size="queryParams.size"
      :total="total"
      @change="getList"
    />

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'create' ? '新增检查' : '编辑检查'"
      width="600px"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="检查位置" prop="location">
          <el-input v-model="form.location" placeholder="请输入检查位置" />
        </el-form-item>
        <el-form-item label="检查结果" prop="result">
          <el-input
            v-model="form.result"
            type="textarea"
            :rows="4"
            placeholder="请输入检查结果"
          />
        </el-form-item>
        <el-form-item label="检查状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择检查状态">
            <el-option :value="0" label="异常" />
            <el-option :value="1" label="正常" />
          </el-select>
        </el-form-item>
        <el-form-item label="检查时间" prop="inspectionTime">
          <el-date-picker
            v-model="form.inspectionTime"
            type="datetime"
            placeholder="请选择检查时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DDTHH:mm:ss"
            :default-time="new Date(2000, 1, 1, 0, 0, 0)"
          />
        </el-form-item>
        <el-form-item label="检查图片" prop="imageUrls">
          <el-upload
            v-model:file-list="fileList"
            :http-request="customUpload"
            list-type="picture-card"
            :limit="5"
            :before-upload="beforeUpload"
            :on-success="handleUploadSuccess"
            :on-remove="handleUploadRemove"
          >
            <el-icon><Plus /></el-icon>
            <template #tip>
              <div class="el-upload__tip">
                只能上传jpg/png文件，且不超过2MB
              </div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="检查详情" size="600px">
      <template #default>
        <div class="detail">
          <div class="detail-item">
            <span class="label">检查人：</span>
            <span class="value">{{ detail?.inspectorName }}</span>
          </div>
          <div class="detail-item">
            <span class="label">检查位置：</span>
            <span class="value">{{ detail?.location }}</span>
          </div>
          <div class="detail-item">
            <span class="label">检查结果：</span>
            <span class="value">{{ detail?.result }}</span>
          </div>
          <div class="detail-item">
            <span class="label">检查状态：</span>
            <span class="value">
              <el-tag :type="detail?.status === 1 ? 'success' : 'danger'">
                {{ detail?.status === 1 ? '正常' : '异常' }}
              </el-tag>
            </span>
          </div>
          <div class="detail-item">
            <span class="label">检查时间：</span>
            <span class="value">{{ formatDateTime(detail?.inspectionTime) }}</span>
          </div>
          <div class="detail-item">
            <span class="label">检查图片：</span>
            <div class="value">
              <el-image
                v-if="detail?.imageUrls"
                v-for="(url, index) in detail.imageUrls.split(',').filter(Boolean)"
                :key="index"
                :src="url"
                :preview-src-list="detail.imageUrls.split(',').filter(Boolean)"
                fit="cover"
                class="image"
              />
              <span v-else>暂无图片</span>
            </div>
          </div>
          <div class="detail-item">
            <span class="label">创建时间：</span>
            <span class="value">{{ formatDateTime(detail?.createTime) }}</span>
          </div>
          <div class="detail-item">
            <span class="label">更新时间：</span>
            <span class="value">{{ formatDateTime(detail?.updateTime) }}</span>
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, UploadProps, UploadUserFile } from 'element-plus'
import type { UploadRequestOptions } from 'element-plus/es/components/upload/src/upload'
import { useUserStore } from '@/stores/user'
import type { InspectionRecord } from '@/types/inspection'
import {
  getInspectionRecordList,
  getInspectionRecordById,
  createInspectionRecord,
  updateInspectionRecord,
  deleteInspectionRecord,
} from '@/api/inspection'
import { formatDateTime } from '@/utils/format'
import TableToolbar from '@/components/TableToolbar/index.vue'
import Pagination from '@/components/Pagination/index.vue'
import fileRequest from '@/api/file_request'

const userStore = useUserStore()

// 查询参数
const queryParams = reactive({
  current: 1,
  size: 10,
  location: undefined,
  status: undefined,
  startTime: undefined as string | undefined,
  endTime: undefined as string | undefined,
})

// 时间范围
const timeRange = ref<[string, string] | undefined>()

// 数据列表
const list = ref<InspectionRecord[]>([])
const total = ref(0)
const loading = ref(false)

// 获取数据列表
const getList = async () => {
  loading.value = true
  try {
    // 处理时间范围
    if (timeRange.value) {
      [queryParams.startTime, queryParams.endTime] = timeRange.value
    } else {
      queryParams.startTime = undefined
      queryParams.endTime = undefined
    }
    const res = await getInspectionRecordList(queryParams)
    list.value = res.records
    total.value = res.total
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

// 查询
const handleQuery = () => {
  queryParams.current = 1
  getList()
}

// 重置
const handleReset = () => {
  timeRange.value = undefined
  Object.assign(queryParams, {
    current: 1,
    size: 10,
    location: undefined,
    status: undefined,
    startTime: undefined,
    endTime: undefined,
  })
  getList()
}

// 表单
const formRef = ref<FormInstance>()
const dialogVisible = ref(false)
const dialogType = ref<'create' | 'update'>('create')
const submitLoading = ref(false)

const form = reactive({
  id: 0,
  inspectorId: 0,
  location: '',
  result: '',
  status: 1,
  inspectionTime: '',
  imageUrls: '',
})

const rules = {
  location: [{ required: true, message: '请输入检查位置', trigger: 'blur' }],
  result: [{ required: true, message: '请输入检查结果', trigger: 'blur' }],
  status: [{ required: true, message: '请选择检查状态', trigger: 'change' }],
  inspectionTime: [{ required: true, message: '请选择检查时间', trigger: 'change' }],
}

// 文件上传
const uploadUrl = import.meta.env.VITE_FILE_API + '/file/upload/inspection-images'
const fileList = ref<UploadUserFile[]>([])

const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  const isImage = /^image\/(jpeg|png|gif)$/.test(file.type)
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('只能上传jpg/png/gif格式的图片！')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过2MB！')
    return false
  }
  return true
}

const handleUploadSuccess: UploadProps['onSuccess'] = (response) => {
  const urls = form.imageUrls ? form.imageUrls.split(',').filter(Boolean) : []
  urls.push(response)
  form.imageUrls = urls.join(',')
}

const handleUploadRemove: UploadProps['onRemove'] = (file) => {
  const urls = form.imageUrls ? form.imageUrls.split(',').filter(Boolean) : []
  const index = urls.indexOf(file.url!)
  if (index !== -1) {
    urls.splice(index, 1)
    form.imageUrls = urls.join(',')
  }
}

// 自定义上传方法
const customUpload: UploadProps['httpRequest'] = async (options) => {
  try {
    const response = await fileRequest.upload('inspection-images', options.file as File)
    if (options.onSuccess) {
      options.onSuccess(response)
    }
  } catch (error) {
    if (options.onError) {
      const uploadError = {
        status: 500,
        method: 'POST',
        url: '',
        name: 'Error',
        message: (error as Error).message
      }
      options.onError(uploadError)
    }
    ElMessage.error('上传失败：' + (error as Error).message)
  }
}

// 新增
const handleCreate = () => {
  dialogType.value = 'create'
  form.inspectorId = userStore.userInfo?.id || 0
  dialogVisible.value = true
}

// 编辑
const handleUpdate = (row: InspectionRecord) => {
  dialogType.value = 'update'
  Object.assign(form, row)
  // 处理图片列表
  fileList.value = row.imageUrls
    ? row.imageUrls.split(',').filter(Boolean).map((url) => ({
        name: url.substring(url.lastIndexOf('/') + 1),
        url,
        status: 'success'
      }))
    : []
  dialogVisible.value = true
}

// 删除
const handleDelete = (row: InspectionRecord) => {
  ElMessageBox.confirm('确认删除该检查记录？删除后无法恢复！', '警告', {
    type: 'warning',
  })
    .then(async () => {
      await deleteInspectionRecord(row.id)
      ElMessage.success('删除成功')
      getList()
    })
    .catch(() => {})
}

// 详情
const detail = ref<InspectionRecord>()
const detailVisible = ref(false)

const handleDetail = async (row: InspectionRecord) => {
  const res = await getInspectionRecordById(row.id)
  detail.value = res
  detailVisible.value = true
}

// 重置表单
const resetForm = () => {
  if (formRef.value) {
    formRef.value.resetFields()
  }
  Object.assign(form, {
    id: 0,
    inspectorId: 0,
    location: '',
    result: '',
    status: 1,
    inspectionTime: '',
    imageUrls: '',
  })
  fileList.value = []
}

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  submitLoading.value = true
  try {
    if (dialogType.value === 'create') {
      await createInspectionRecord(form)
      ElMessage.success('新增成功')
    } else {
      await updateInspectionRecord(form)
      ElMessage.success('更新成功')
    }
    dialogVisible.value = false
    getList()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.inspection {
  padding: 20px;

  .toolbar {
    margin-bottom: 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;

    .left {
      display: flex;
      gap: 10px;
    }
  }

  .search-form {
    margin-bottom: 20px;
    
    :deep(.el-form-item) {
      margin-bottom: 18px;
      margin-right: 18px;
      
      .el-input {
        width: 200px;
      }
      
      .form-select {
        width: 200px;
      }
      
      .el-date-editor {
        width: 360px;
      }
    }
  }

  .detail {
    .detail-item {
      margin-bottom: 20px;

      .label {
        display: inline-block;
        width: 100px;
        color: #606266;
      }

      .value {
        color: #303133;
      }

      .image {
        width: 120px;
        height: 120px;
        margin-right: 10px;
        margin-bottom: 10px;
        border-radius: 4px;
      }
    }
  }
}
</style> 