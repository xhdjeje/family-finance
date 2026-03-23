<template>
  <div class="budget-page">
    <div class="card">
      <div class="card-header">
        <span class="title">预算管理</span>
        <el-button type="primary" @click="showDialog()">
          <el-icon><Plus /></el-icon>
          创建预算
        </el-button>
      </div>

      <el-row :gutter="20">
        <el-col v-for="item in budgetExecutions" :key="item.budgetId" :xs="24" :sm="12" :md="8">
          <div class="budget-card" :class="item.status">
            <div class="budget-header">
              <span class="budget-name">预算 #{{ item.budgetId }}</span>
              <el-tag :type="getStatusType(item.status)" size="small">{{ getStatusName(item.status) }}</el-tag>
            </div>
            <div class="budget-amount">
              <span class="used">{{ formatMoney(item.actualAmount) }}</span>
              <span class="total">/ {{ formatMoney(item.plannedAmount) }}</span>
            </div>
            <el-progress 
              :percentage="Math.min(item.usageRate * 100, 100)" 
              :status="item.status === 'danger' ? 'exception' : item.status === 'warning' ? 'warning' : ''"
              :stroke-width="8"
            />
            <div class="budget-footer">
              <span>预测: {{ formatMoney(item.predictedAmount) }}</span>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 创建预算对话框 -->
    <el-dialog v-model="dialogVisible" title="创建预算" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="预算名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入预算名称" />
        </el-form-item>
        <el-form-item label="预算金额" prop="amount">
          <el-input-number v-model="form.amount" :precision="2" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="预算类型" prop="budgetType">
          <el-select v-model="form.budgetType" style="width: 100%">
            <el-option label="总预算" value="total" />
            <el-option label="分类预算" value="category" />
            <el-option label="账户预算" value="account" />
          </el-select>
        </el-form-item>
        <el-form-item label="周期类型" prop="periodType">
          <el-select v-model="form.periodType" style="width: 100%">
            <el-option label="月度" value="month" />
            <el-option label="年度" value="year" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onActivated, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useDataRefreshStore } from '@/stores/dataRefresh'
import { budgetApi } from '@/api'
import dayjs from 'dayjs'

const userStore = useUserStore()
const dataRefreshStore = useDataRefreshStore()

const budgetExecutions = ref([])
const dialogVisible = ref(false)
const loading = ref(false)
const formRef = ref()

const form = reactive({
  name: '',
  amount: 0,
  budgetType: 'total',
  periodType: 'month',
  startDate: dayjs().startOf('month').format('YYYY-MM-DD'),
  endDate: dayjs().endOf('month').format('YYYY-MM-DD')
})

const rules = {
  name: [{ required: true, message: '请输入预算名称', trigger: 'blur' }],
  amount: [{ required: true, message: '请输入预算金额', trigger: 'blur' }]
}

const formatMoney = (value) => {
  if (value == null) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
}

const getStatusType = (status) => {
  switch (status) {
    case 'warning': return 'warning'
    case 'danger': return 'danger'
    default: return 'success'
  }
}

const getStatusName = (status) => {
  switch (status) {
    case 'warning': return '预警'
    case 'danger': return '超支'
    default: return '正常'
  }
}

const loadData = async () => {
  const familyId = userStore.currentFamily?.id
  if (!familyId) return
  
  try {
    const res = await budgetApi.getDashboard(familyId)
    if (res.code === 200) {
      budgetExecutions.value = res.data
    }
  } catch (error) {
    console.error(error)
  }
}

const showDialog = () => {
  Object.assign(form, {
    name: '',
    amount: 0,
    budgetType: 'total',
    periodType: 'month',
    startDate: dayjs().startOf('month').format('YYYY-MM-DD'),
    endDate: dayjs().endOf('month').format('YYYY-MM-DD')
  })
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const familyId = userStore.currentFamily?.id
  loading.value = true

  try {
    await budgetApi.create(form, familyId)
    ElMessage.success('创建成功')
    dialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})

// 每次进入页面都刷新数据
onActivated(() => {
  loadData()
})

// 监听全局数据刷新事件
watch(() => dataRefreshStore.refreshVersion, () => {
  loadData()
})
</script>

<style lang="scss" scoped>
.budget-page {
  .card {
    background: #fff;
    border-radius: 12px;
    padding: 20px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 20px;

      .title {
        font-size: 18px;
        font-weight: 600;
        color: #333;
      }
    }
  }

  .budget-card {
    background: #fff;
    border: 1px solid #e8e8e8;
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 20px;

    &.warning {
      border-color: #faad14;
    }

    &.danger {
      border-color: #f5222d;
    }

    .budget-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .budget-name {
        font-size: 16px;
        font-weight: 600;
        color: #333;
      }
    }

    .budget-amount {
      margin-bottom: 12px;

      .used {
        font-size: 24px;
        font-weight: bold;
        color: #333;
      }

      .total {
        font-size: 14px;
        color: #999;
      }
    }

    .budget-footer {
      margin-top: 12px;
      font-size: 12px;
      color: #999;
    }
  }
}
</style>
