<template>
  <div class="feedback">
    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="left">
        <el-button type="primary" @click="handleCreate">
          <el-icon><Plus /></el-icon>
          新增反馈
        </el-button>
        <el-button type="primary" :loading="loading" @click="getList">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
        <span v-if="isAdmin" class="role-indicator">
          <el-tag type="success">管理员模式</el-tag>
        </span>
        <span v-else class="role-indicator">
          <el-tag type="info">用户模式</el-tag>
        </span>
      </div>
    </div>

    <!-- 搜索表单 -->
    <el-form :model="queryParams" inline class="search-form">
      <el-form-item label="反馈用户" v-if="isAdmin">
        <el-input 
          v-model="queryParams.userName" 
          placeholder="请输入用户名" 
          clearable 
          class="form-select"
          @keyup.enter="handleQuery"
        >
          <template #suffix>
            <el-icon class="el-input__icon" v-if="queryParams.userName" @click="queryParams.userName = ''">
              <CircleClose />
            </el-icon>
          </template>
        </el-input>
      </el-form-item>
      <el-form-item label="反馈类型">
        <el-select v-model="queryParams.type" placeholder="请选择反馈类型" clearable class="form-select">
          <el-option :value="1" label="功能建议" />
          <el-option :value="2" label="问题反馈" />
          <el-option :value="3" label="其他" />
        </el-select>
      </el-form-item>
      <el-form-item label="处理状态">
        <el-select v-model="queryParams.status" placeholder="请选择处理状态" clearable class="form-select">
          <el-option :value="0" label="待处理" />
          <el-option :value="1" label="处理中" />
          <el-option :value="2" label="已处理" />
        </el-select>
      </el-form-item>
      <el-form-item label="反馈时间">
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
      <el-table-column prop="userName" label="反馈用户" width="120" show-overflow-tooltip />
      <el-table-column prop="type" label="反馈类型" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.type === 1 ? 'success' : row.type === 2 ? 'danger' : 'info'">
            {{ row.type === 1 ? '功能建议' : row.type === 2 ? '问题反馈' : '其他' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="反馈内容" min-width="200" show-overflow-tooltip />
      <el-table-column prop="status" label="处理状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'info' : row.status === 1 ? 'warning' : 'success'">
            {{ row.status === 0 ? '待处理' : row.status === 1 ? '处理中' : '已处理' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reply" label="处理回复" min-width="200" show-overflow-tooltip />
      <el-table-column prop="createTime" label="反馈时间" width="180" align="center">
        <template #default="{ row }">
          {{ formatDateTime(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleDetail(row)">
            <el-icon><View /></el-icon>
            详情
          </el-button>
          <el-button link type="primary" @click="handleReply(row)" v-if="isAdmin">
            <el-icon><ChatDotRound /></el-icon>
            回复
          </el-button>
          <el-button link type="danger" @click="handleDelete(row)" v-if="isAdmin || row.userId === userStore.userInfo?.id">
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

    <!-- 详情对话框 -->
    <el-dialog
      v-model="detailVisible"
      title="反馈详情"
      width="600px"
    >
      <div class="detail">
        <div class="detail-item">
          <span class="label">反馈用户：</span>
          <span class="value">{{ detail?.userName }}</span>
        </div>
        <div class="detail-item">
          <span class="label">反馈类型：</span>
          <span class="value">
            <el-tag :type="detail?.type === 1 ? 'success' : detail?.type === 2 ? 'danger' : 'info'">
              {{ detail?.type === 1 ? '功能建议' : detail?.type === 2 ? '问题反馈' : '其他' }}
            </el-tag>
          </span>
        </div>
        <div class="detail-item">
          <span class="label">反馈内容：</span>
          <span class="value">{{ detail?.content }}</span>
        </div>
        <div class="detail-item">
          <span class="label">处理状态：</span>
          <span class="value">
            <el-tag :type="detail?.status === 0 ? 'info' : detail?.status === 1 ? 'warning' : 'success'">
              {{ detail?.status === 0 ? '待处理' : detail?.status === 1 ? '处理中' : '已处理' }}
            </el-tag>
          </span>
        </div>
        <div class="detail-item">
          <span class="label">处理回复：</span>
          <span class="value">{{ detail?.reply || '暂无回复' }}</span>
        </div>
        <div class="detail-item">
          <span class="label">反馈时间：</span>
          <span class="value">{{ formatDateTime(detail?.createTime) }}</span>
        </div>
      </div>
    </el-dialog>

    <!-- 回复对话框 -->
    <el-dialog
      v-model="replyVisible"
      title="处理回复"
      width="500px"
      @close="resetReplyForm"
    >
      <el-form ref="replyFormRef" :model="replyForm" :rules="replyRules" label-width="100px">
        <el-form-item label="处理状态" prop="status">
          <el-select v-model="replyForm.status" placeholder="请选择处理状态">
            <el-option :value="1" label="处理中" />
            <el-option :value="2" label="已处理" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理回复" prop="reply">
          <el-input
            v-model="replyForm.reply"
            type="textarea"
            :rows="4"
            placeholder="请输入处理回复"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitReplyForm">确定</el-button>
      </template>
    </el-dialog>

    <!-- 新增对话框 -->
    <el-dialog
      v-model="dialogVisible"
      title="新增反馈"
      width="500px"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="反馈类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择反馈类型">
            <el-option :value="1" label="功能建议" />
            <el-option :value="2" label="问题反馈" />
            <el-option :value="3" label="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="反馈内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="4"
            placeholder="请输入反馈内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { useUserStore } from '@/stores/user'
import type { Feedback } from '@/types/feedback'
import {
  getFeedbackList,
  getFeedbackById,
  createFeedback,
  replyFeedback,
  deleteFeedback,
} from '@/api/feedback'
import { formatDateTime, formatFeedbackType, formatStatus } from '@/utils/format'
import { Plus, Delete, View, Refresh, Search, CircleClose, ChatDotRound } from '@element-plus/icons-vue'
import Pagination from '@/components/Pagination/index.vue'

const userStore = useUserStore()

// 计算属性：是否为管理员
const isAdmin = computed(() => {
  return userStore.userInfo?.role === 1
})

// 查询参数
const queryParams = reactive({
  current: 1,
  size: 10,
  userId: undefined as number | undefined,
  userName: undefined as string | undefined,
  type: undefined,
  status: undefined,
  startTime: undefined,
  endTime: undefined,
})

// 时间范围
const timeRange = ref<[string, string]>()

// 数据列表
const list = ref<Feedback[]>([])
const total = ref(0)
const loading = ref(false)

// 获取数据列表
const getList = async () => {
  loading.value = true
  try {
    // 处理时间范围
    if (timeRange.value) {
      queryParams.startTime = timeRange.value[0]
      queryParams.endTime = timeRange.value[1]
    } else {
      queryParams.startTime = undefined
      queryParams.endTime = undefined
    }

    // 构建查询参数
    const apiParams: any = { ...queryParams }
    
    // 非管理员只能查看自己的反馈
    if (!isAdmin.value) {
      // 普通用户强制使用自己的userId
      apiParams.userId = userStore.userInfo?.id
      // 普通用户不允许按用户名查询
      delete apiParams.userName
    } else {
      // 管理员不设置userId，可以查看所有反馈
      delete apiParams.userId
      // 如果管理员输入了用户名，保留userName参数
    }

    console.log('查询参数:', apiParams)
    const res = await getFeedbackList(apiParams)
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
    userName: undefined,
    type: undefined,
    status: undefined,
    startTime: undefined,
    endTime: undefined,
    userId: undefined // 确保重置userId
  })
  
  getList()
}

// 新增表单
const formRef = ref<FormInstance>()
const dialogVisible = ref(false)
const submitLoading = ref(false)

const form = reactive({
  userId: 0,
  type: undefined,
  content: '',
})

const rules = {
  type: [{ required: true, message: '请选择反馈类型', trigger: 'change' }],
  content: [{ required: true, message: '请输入反馈内容', trigger: 'blur' }],
}

// 新增
const handleCreate = () => {
  form.userId = userStore.userInfo?.id || 0
  dialogVisible.value = true
}

// 重置表单
const resetForm = () => {
  if (formRef.value) {
    formRef.value.resetFields()
  }
  Object.assign(form, {
    userId: 0,
    type: undefined,
    content: '',
  })
}

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  submitLoading.value = true
  try {
    await createFeedback(form)
    ElMessage.success('提交成功')
    dialogVisible.value = false
    getList()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

// 回复表单
const replyFormRef = ref<FormInstance>()
const replyVisible = ref(false)
const currentFeedback = ref<Feedback>()

const replyForm = reactive({
  id: 0,
  status: undefined,
  reply: '',
})

const replyRules = {
  status: [{ required: true, message: '请选择处理状态', trigger: 'change' }],
  reply: [{ required: true, message: '请输入回复内容', trigger: 'blur' }],
}

// 回复
const handleReply = (row: Feedback) => {
  // 普通用户不能回复反馈
  if (!isAdmin.value) {
    ElMessage.warning('只有管理员可以回复反馈')
    return
  }
  
  currentFeedback.value = row
  replyForm.id = row.id
  replyVisible.value = true
}

// 重置回复表单
const resetReplyForm = () => {
  if (replyFormRef.value) {
    replyFormRef.value.resetFields()
  }
  Object.assign(replyForm, {
    id: 0,
    status: undefined,
    reply: '',
  })
  currentFeedback.value = undefined
}

// 提交回复
const submitReplyForm = async () => {
  if (!replyFormRef.value) return
  await replyFormRef.value.validate()
  submitLoading.value = true
  try {
    await replyFeedback(replyForm)
    ElMessage.success('回复成功')
    replyVisible.value = false
    getList()
  } catch (error) {
    console.error(error)
  } finally {
    submitLoading.value = false
  }
}

// 删除
const handleDelete = (row: Feedback) => {
  // 普通用户只能删除自己的反馈
  if (!isAdmin.value && row.userId !== userStore.userInfo?.id) {
    ElMessage.warning('您没有权限删除他人的反馈')
    return
  }
  
  ElMessageBox.confirm('确认删除该反馈记录？删除后无法恢复！', '警告', {
    type: 'warning',
  })
    .then(async () => {
      await deleteFeedback(row.id)
      ElMessage.success('删除成功')
      getList()
    })
    .catch(() => {})
}

// 详情
const detail = ref<Feedback>()
const detailVisible = ref(false)

const handleDetail = async (row: Feedback) => {
  const res = await getFeedbackById(row.id)
  detail.value = res
  detailVisible.value = true
}

onMounted(() => {
  // 初始化时不预设任何userId，在getList中处理
  getList()
})
</script>

<style lang="scss" scoped>
.feedback {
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
}
</style> 