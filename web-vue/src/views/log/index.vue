<template>
  <div class="log">
    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="left">
        <el-button type="primary" @click="handleCreate">
          <el-icon><Plus /></el-icon>
          新增日志
        </el-button>
        <el-button type="danger" @click="handleBatchDelete" :disabled="selectedIds.length === 0">
          <el-icon><Delete /></el-icon>
          批量删除
        </el-button>
        <el-button type="warning" @click="handleBatchUpdateStatus" :disabled="selectedIds.length === 0">
          <el-icon><Edit /></el-icon>
          批量修改状态
        </el-button>
        <el-button type="danger" @click="handleClear">
          <el-icon><Delete /></el-icon>
          清空所有
        </el-button>
      </div>
      <div>
        <el-button type="primary" :loading="loading" @click="getList">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>
    </div>

    <!-- 搜索表单 -->
    <el-form :model="queryParams" inline class="search-form">
      <el-form-item label="操作类型">
        <el-select v-model="queryParams.type" placeholder="请选择操作类型" clearable class="form-select">
          <el-option :value="1" label="登录日志" />
          <el-option :value="2" label="操作日志" />
          <el-option :value="3" label="异常日志" />
        </el-select>
      </el-form-item>
      <el-form-item label="操作状态">
        <el-select v-model="queryParams.status" placeholder="请选择操作状态" clearable class="form-select">
          <el-option :value="0" label="失败" />
          <el-option :value="1" label="成功" />
        </el-select>
      </el-form-item>
      <el-form-item label="操作时间">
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
    <el-table 
      v-loading="loading" 
      :data="list" 
      border 
      stripe
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="55" />
      <el-table-column type="index" label="序号" width="60" align="center" />
      <el-table-column prop="userName" label="操作用户" width="120" show-overflow-tooltip />
      <el-table-column prop="type" label="操作类型" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.type === 1 ? 'info' : row.type === 2 ? 'success' : 'warning'">
            {{ formatLogType(row.type) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="module" label="操作模块" width="120" show-overflow-tooltip />
      <el-table-column prop="description" label="操作描述" min-width="200" show-overflow-tooltip />
      <el-table-column prop="ip" label="操作IP" width="130" show-overflow-tooltip />
      <el-table-column prop="status" label="操作状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'danger' : 'success'">
            {{ formatStatus(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="操作时间" width="180" align="center">
        <template #default="{ row }">
          {{ formatDateTime(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleDetail(row)">
            <el-icon><View /></el-icon>
            详情
          </el-button>
          <el-button link type="warning" @click="handleUpdateStatus(row)">
            <el-icon><Edit /></el-icon>
            修改状态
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

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="日志详情" size="500px">
      <template #default>
        <div class="detail">
          <div class="detail-item">
            <span class="label">操作用户：</span>
            <span class="value">{{ detail?.userName }}</span>
          </div>
          <div class="detail-item">
            <span class="label">操作类型：</span>
            <span class="value">
              <el-tag :type="detail?.type === 1 ? 'info' : detail?.type === 2 ? 'success' : 'warning'">
                {{ formatLogType(detail?.type) }}
              </el-tag>
            </span>
          </div>
          <div class="detail-item">
            <span class="label">操作模块：</span>
            <span class="value">{{ detail?.module }}</span>
          </div>
          <div class="detail-item">
            <span class="label">操作描述：</span>
            <span class="value">{{ detail?.description }}</span>
          </div>
          <div class="detail-item">
            <span class="label">请求方法：</span>
            <span class="value">{{ detail?.method }}</span>
          </div>
          <div class="detail-item">
            <span class="label">请求参数：</span>
            <span class="value">{{ detail?.params }}</span>
          </div>
          <div class="detail-item">
            <span class="label">操作IP：</span>
            <span class="value">{{ detail?.ip }}</span>
          </div>
          <div class="detail-item">
            <span class="label">操作地点：</span>
            <span class="value">{{ detail?.location }}</span>
          </div>
          <div class="detail-item">
            <span class="label">操作状态：</span>
            <span class="value">
              <el-tag :type="detail?.status === 0 ? 'danger' : 'success'">
                {{ formatStatus(detail?.status) }}
              </el-tag>
            </span>
          </div>
          <div class="detail-item">
            <span class="label">错误信息：</span>
            <span class="value">{{ detail?.error || '无' }}</span>
          </div>
          <div class="detail-item">
            <span class="label">操作时间：</span>
            <span class="value">{{ formatDateTime(detail?.createTime) }}</span>
          </div>
        </div>
      </template>
    </el-drawer>

    <!-- 新增日志对话框 -->
    <el-dialog
      v-model="dialogVisible"
      title="新增系统日志"
      width="600px"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="操作类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择操作类型">
            <el-option :value="1" label="登录日志" />
            <el-option :value="2" label="操作日志" />
            <el-option :value="3" label="异常日志" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作模块" prop="module">
          <el-input v-model="form.module" placeholder="请输入操作模块" />
        </el-form-item>
        <el-form-item label="操作描述" prop="description">
          <el-input v-model="form.description" placeholder="请输入操作描述" />
        </el-form-item>
        <el-form-item label="方法名称" prop="method">
          <el-input v-model="form.method" placeholder="请输入方法名称" />
        </el-form-item>
        <el-form-item label="操作参数" prop="params">
          <el-input v-model="form.params" type="textarea" :rows="3" placeholder="请输入操作参数" />
        </el-form-item>
        <el-form-item label="操作状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">成功</el-radio>
            <el-radio :label="0">失败</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="错误信息" prop="error" v-if="form.status === 0">
          <el-input v-model="form.error" type="textarea" :rows="3" placeholder="请输入错误信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>

    <!-- 添加修改状态对话框 -->
    <el-dialog
      v-model="statusDialogVisible"
      title="修改日志状态"
      width="500px"
      @close="resetStatusForm"
    >
      <!-- 添加日志信息提示 -->
      <div class="log-info-box" v-if="currentLog">
        <div class="info-item">
          <span class="info-label">操作用户：</span>
          <span class="info-value">{{ currentLog.userName || '未知用户' }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">操作类型：</span>
          <span class="info-value">{{ formatLogType(currentLog.type) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">操作描述：</span>
          <span class="info-value">{{ currentLog.description }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">操作时间：</span>
          <span class="info-value">{{ formatDateTime(currentLog.createTime) }}</span>
        </div>
      </div>
      <el-divider v-if="currentLog" />
      
      <el-form ref="statusFormRef" :model="statusForm" :rules="statusRules" label-width="100px">
        <el-form-item label="操作状态" prop="status">
          <el-radio-group v-model="statusForm.status">
            <el-radio :label="1">成功</el-radio>
            <el-radio :label="0">失败</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="错误信息" prop="error" v-if="statusForm.status === 0">
          <el-input
            v-model="statusForm.error"
            type="textarea"
            :rows="3"
            placeholder="请输入错误信息"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="statusLoading" @click="submitStatusForm">确定</el-button>
      </template>
    </el-dialog>

    <!-- 批量修改状态对话框 -->
    <el-dialog
      v-model="batchStatusDialogVisible"
      title="批量修改日志状态"
      width="500px"
      @close="resetBatchStatusForm"
    >
      <div class="batch-tip">
        您已选择 <span class="highlight">{{ selectedIds.length }}</span> 条日志记录进行批量状态修改
      </div>
      
      <el-form ref="batchStatusFormRef" :model="batchStatusForm" :rules="batchStatusRules" label-width="100px">
        <el-form-item label="目标状态" prop="status">
          <el-radio-group v-model="batchStatusForm.status">
            <el-radio :label="1">成功</el-radio>
            <el-radio :label="0">失败</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="错误信息" prop="error" v-if="batchStatusForm.status === 0">
          <el-input
            v-model="batchStatusForm.error"
            type="textarea"
            :rows="3"
            placeholder="请输入错误信息（将应用于所有选中的记录）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchStatusDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="batchStatusLoading" @click="submitBatchStatusForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance } from 'element-plus'
import type { Log } from '@/types/log'
import {
  getLogList,
  getLogById,
  deleteLog,
  clearLog,
  createLog,
  updateLogStatus
} from '@/api/log'
import { formatDateTime, formatLogType, formatStatus } from '@/utils/format'
import { Plus, Delete, View, Refresh, Search, Edit } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination/index.vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// 查询参数
const queryParams = reactive({
  current: 1,
  size: 10,
  type: undefined as number | undefined,
  status: undefined as number | undefined,
  startTime: undefined as string | undefined,
  endTime: undefined as string | undefined,
})

// 时间范围
const timeRange = ref<[string, string] | undefined>()

// 数据列表
const list = ref<Log[]>([])
const total = ref(0)
const loading = ref(false)

// 选中的数据ID
const selectedIds = ref<number[]>([])

// 获取数据列表
const getList = async () => {
  loading.value = true
  try {
    // 处理时间范围
    if (timeRange.value) {
      // 确保时间格式符合ISO 8601标准
      queryParams.startTime = timeRange.value[0]
      queryParams.endTime = timeRange.value[1]
    } else {
      queryParams.startTime = undefined
      queryParams.endTime = undefined
    }
    const res = await getLogList(queryParams)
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
    type: undefined,
    status: undefined,
    startTime: undefined,
    endTime: undefined,
  })
  getList()
}

// 详情
const detail = ref<Log>()
const detailVisible = ref(false)

const handleDetail = async (row: Log) => {
  const res = await getLogById(row.id)
  detail.value = res
  detailVisible.value = true
}

// 多选变化
const handleSelectionChange = (selection: Log[]) => {
  selectedIds.value = selection.map(item => item.id)
}

// 批量删除
const handleBatchDelete = () => {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请至少选择一条记录')
    return
  }

  ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 条日志记录吗？删除后无法恢复！`, '警告', {
    type: 'warning',
  })
    .then(async () => {
      try {
        // 逐个删除选中的记录
        for (const id of selectedIds.value) {
          await deleteLog(id)
        }
        ElMessage.success('批量删除成功')
        getList()
      } catch (error) {
        console.error('批量删除失败:', error)
        ElMessage.error('批量删除失败')
      }
    })
    .catch(() => {})
}

// 清空所有
const handleClear = () => {
  ElMessageBox.confirm('确认清空所有日志记录吗？清空后无法恢复！', '警告', {
    type: 'warning',
  })
    .then(async () => {
      try {
        await clearLog()
        ElMessage.success('清空日志成功')
        getList()
      } catch (error) {
        console.error('清空日志失败:', error)
        ElMessage.error('清空日志失败')
      }
    })
    .catch(() => {})
}

// 删除单条记录
const handleDelete = (row: Log) => {
  ElMessageBox.confirm('确认删除该日志记录吗？删除后无法恢复！', '警告', {
    type: 'warning',
  })
    .then(async () => {
      try {
        await deleteLog(row.id)
        ElMessage.success('删除成功')
        getList()
      } catch (error) {
        console.error('删除失败:', error)
        ElMessage.error('删除失败')
      }
    })
    .catch(() => {})
}

// 新增表单
const formRef = ref<FormInstance>()
const dialogVisible = ref(false)
const submitLoading = ref(false)

const form = reactive({
  type: undefined as number | undefined,
  module: '',
  description: '',
  method: '',
  params: '',
  status: 1,
  error: '',
})

const rules = {
  type: [{ required: true, message: '请选择操作类型', trigger: 'change' }],
  module: [{ required: true, message: '请输入操作模块', trigger: 'blur' }],
  description: [{ required: true, message: '请输入操作描述', trigger: 'blur' }],
  method: [{ required: true, message: '请输入方法名称', trigger: 'blur' }],
  status: [{ required: true, message: '请选择操作状态', trigger: 'change' }],
}

// 新增
const handleCreate = () => {
  dialogVisible.value = true
}

// 重置表单
const resetForm = () => {
  if (formRef.value) {
    formRef.value.resetFields()
  }
  Object.assign(form, {
    type: undefined,
    module: '',
    description: '',
    method: '',
    params: '',
    status: 1,
    error: '',
  })
}

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  submitLoading.value = true
  try {
    // 确保表单中的所有字段都有值，避免空字段
    const data = { ...form };
    
    // 添加用户ID
    if (userStore.userInfo?.id) {
      data.userId = userStore.userInfo.id;
    }
    
    // 设置必填字段的默认值
    if (!data.module || data.module.trim() === '') {
      data.module = '手动记录';
    }
    
    if (!data.description || data.description.trim() === '') {
      data.description = '手动创建的系统日志';
    }
    
    if (!data.method || data.method.trim() === '') {
      data.method = 'MANUAL';
    }
    
    // 如果是错误日志但没有提供错误信息
    if (data.type === 3 && (!data.error || data.error.trim() === '')) {
      data.error = '未提供错误详情';
    }
    
    await createLog(data)
    ElMessage.success('新增成功')
    dialogVisible.value = false
    getList()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

// 添加修改状态相关变量和方法
const statusDialogVisible = ref(false)
const statusLoading = ref(false)
const statusFormRef = ref<FormInstance>()
const currentLog = ref<Log | null>(null) // 当前正在操作的日志对象

const statusForm = reactive({
  id: 0,
  status: 1,
  error: ''
})

const statusRules = {
  status: [
    { required: true, message: '请选择操作状态', trigger: 'change' }
  ]
}

// 打开修改状态对话框
const handleUpdateStatus = (row: Log) => {
  statusForm.id = row.id
  statusForm.status = row.status
  statusForm.error = row.error || ''
  currentLog.value = row // 保存当前操作的日志对象
  statusDialogVisible.value = true
}

// 重置状态表单
const resetStatusForm = () => {
  if (statusFormRef.value) {
    statusFormRef.value.resetFields()
  }
  statusForm.id = 0
  statusForm.status = 1
  statusForm.error = ''
  currentLog.value = null // 重置当前日志对象
}

// 提交状态修改
const submitStatusForm = async () => {
  if (!statusFormRef.value) return
  await statusFormRef.value.validate()
  
  // 添加确认提示，根据状态变更类型给不同提示
  const isChangingStatus = currentLog.value && currentLog.value.status !== statusForm.status
  const statusChangeText = isChangingStatus 
    ? `确认将日志状态从"${formatStatus(currentLog.value?.status)}"修改为"${formatStatus(statusForm.status)}"吗？` 
    : '确认修改日志状态吗？'
    
  ElMessageBox.confirm(statusChangeText, '提示', {
    type: 'warning',
    confirmButtonText: '确认',
    cancelButtonText: '取消'
  }).then(async () => {
    statusLoading.value = true
    try {
      await updateLogStatus({
        id: statusForm.id,
        status: statusForm.status,
        error: statusForm.status === 0 ? statusForm.error : undefined
      })
      
      // 更新本地数据，避免重新请求
      const index = list.value.findIndex(item => item.id === statusForm.id)
      if (index !== -1) {
        list.value[index].status = statusForm.status
        list.value[index].error = statusForm.status === 0 ? statusForm.error : null
        // 如果是登录日志，更新描述
        if (list.value[index].type === 1) {
          list.value[index].description = statusForm.status === 1 ? '登录成功' : '登录失败'
        }
      }
      
      ElMessage.success('修改状态成功')
      statusDialogVisible.value = false
      getList() // 刷新列表
    } catch (error) {
      console.error('修改状态失败:', error)
      ElMessage.error('修改状态失败')
    } finally {
      statusLoading.value = false
    }
  }).catch(() => {
    // 用户取消操作
  })
}

// 批量修改状态相关变量和方法
const batchStatusDialogVisible = ref(false)
const batchStatusLoading = ref(false)
const batchStatusFormRef = ref<FormInstance>()

const batchStatusForm = reactive({
  status: 1,
  error: ''
})

const batchStatusRules = {
  status: [
    { required: true, message: '请选择操作状态', trigger: 'change' }
  ]
}

// 打开批量修改状态对话框
const handleBatchUpdateStatus = () => {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请至少选择一条记录')
    return
  }
  
  batchStatusDialogVisible.value = true
}

// 重置批量状态表单
const resetBatchStatusForm = () => {
  if (batchStatusFormRef.value) {
    batchStatusFormRef.value.resetFields()
  }
  batchStatusForm.status = 1
  batchStatusForm.error = ''
}

// 提交批量状态修改
const submitBatchStatusForm = async () => {
  if (!batchStatusFormRef.value) return
  await batchStatusFormRef.value.validate()
  
  ElMessageBox.confirm(`确认将选中的 ${selectedIds.value.length} 条日志记录状态修改为"${formatStatus(batchStatusForm.status)}"吗？`, '提示', {
    type: 'warning',
    confirmButtonText: '确认',
    cancelButtonText: '取消'
  }).then(async () => {
    batchStatusLoading.value = true
    try {
      // 依次修改选中的日志状态
      for (const id of selectedIds.value) {
        await updateLogStatus({
          id,
          status: batchStatusForm.status,
          error: batchStatusForm.status === 0 ? batchStatusForm.error : undefined
        })
      }
      
      ElMessage.success('批量修改状态成功')
      batchStatusDialogVisible.value = false
      getList() // 刷新列表
    } catch (error) {
      console.error('批量修改状态失败:', error)
      ElMessage.error('批量修改状态失败')
    } finally {
      batchStatusLoading.value = false
    }
  }).catch(() => {
    // 用户取消操作
  })
}

onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.log {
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
    }
  }

  .log-info-box {
    background-color: #f8f8f8;
    border-radius: 4px;
    padding: 12px 15px;
    margin-bottom: 15px;
    
    .info-item {
      display: flex;
      margin-bottom: 8px;
      
      &:last-child {
        margin-bottom: 0;
      }
      
      .info-label {
        width: 80px;
        color: #606266;
        font-weight: 500;
      }
      
      .info-value {
        flex: 1;
        color: #303133;
      }
    }
  }

  .batch-tip {
    margin-bottom: 20px;
    padding: 10px 15px;
    background-color: #ecf8ff;
    border-radius: 4px;
    color: #409eff;
    
    .highlight {
      font-weight: bold;
      margin: 0 4px;
    }
  }
}
</style> 