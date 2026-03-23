<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-content">
            <div class="stat-label">本月收入</div>
            <div class="stat-value income">{{ formatMoney(summary.income) }}</div>
          </div>
          <div class="stat-icon green">
            <el-icon :size="24"><Top /></el-icon>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-content">
            <div class="stat-label">本月支出</div>
            <div class="stat-value expense">{{ formatMoney(summary.expense) }}</div>
          </div>
          <div class="stat-icon red">
            <el-icon :size="24"><Bottom /></el-icon>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-content">
            <div class="stat-label">本月结余</div>
            <div class="stat-value" :class="summary.balance >= 0 ? 'income' : 'expense'">{{ formatMoney(summary.balance) }}</div>
          </div>
          <div class="stat-icon blue">
            <el-icon :size="24"><Wallet /></el-icon>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-content">
            <div class="stat-label">账户总额</div>
            <div class="stat-value">{{ formatMoney(totalBalance) }}</div>
          </div>
          <div class="stat-icon blue">
            <el-icon :size="24"><CreditCard /></el-icon>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 快捷操作 -->
    <el-row :gutter="20">
      <el-col :xs="24" :lg="16">
        <!-- 预算预警 -->
        <div class="card">
          <div class="card-header">
            <span class="title">预算执行</span>
            <el-button text type="primary" @click="$router.push('/budgets')">查看全部</el-button>
          </div>
          <div v-if="budgetExecutions.length === 0" class="empty-state">
            <el-empty description="暂无预算数据">
              <el-button type="primary" @click="$router.push('/budgets')">创建预算</el-button>
            </el-empty>
          </div>
          <div v-else class="budget-list">
            <div v-for="item in budgetExecutions" :key="item.budgetId" class="budget-item">
              <div class="budget-info">
                <span class="budget-name">{{ item.budgetName || '预算' + item.budgetId }}</span>
                <span class="budget-amount">{{ formatMoney(item.actualAmount) }} / {{ formatMoney(item.plannedAmount) }}</span>
              </div>
              <el-progress 
                :percentage="Math.min(item.usageRate * 100, 100)" 
                :status="getBudgetStatus(item.status)"
                :stroke-width="10"
              />
            </div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="8">
        <!-- 快捷记账 -->
        <div class="card quick-add">
          <div class="card-header">
            <span class="title">快捷记账</span>
          </div>
          <div class="quick-actions">
            <el-button type="primary" size="large" @click="$router.push('/transaction/new')">
              <el-icon><Plus /></el-icon>
              记一笔
            </el-button>
            <el-button size="large" @click="$router.push('/transactions')">
              <el-icon><List /></el-icon>
              查看记录
            </el-button>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch, onActivated } from 'vue'
import { useUserStore } from '@/stores/user'
import { useDataRefreshStore } from '@/stores/dataRefresh'
import { statisticsApi, budgetApi, accountApi } from '@/api'
import dayjs from 'dayjs'

const userStore = useUserStore()
const dataRefreshStore = useDataRefreshStore()

const summary = ref({
  income: 0,
  expense: 0,
  balance: 0
})
const budgetExecutions = ref([])
const accounts = ref([])

const totalBalance = computed(() => {
  return accounts.value.reduce((sum, acc) => sum + (acc.balance || 0), 0)
})

const formatMoney = (value) => {
  if (value == null) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const getBudgetStatus = (status) => {
  switch (status) {
    case 'warning': return 'warning'
    case 'danger': return 'exception'
    default: return ''
  }
}

const loadData = async () => {
  const familyId = userStore.currentFamily?.id
  if (!familyId) return

  const now = dayjs()
  const startDate = now.startOf('month').format('YYYY-MM-DD')
  const endDate = now.endOf('month').format('YYYY-MM-DD')

  try {
    const [summaryRes, budgetRes, accountRes] = await Promise.all([
      statisticsApi.getSummary(familyId, startDate, endDate),
      budgetApi.getDashboard(familyId),
      accountApi.getList(familyId)
    ])
    
    if (summaryRes.code === 200) {
      summary.value = summaryRes.data
    }
    if (budgetRes.code === 200) {
      budgetExecutions.value = budgetRes.data
    }
    if (accountRes.code === 200) {
      accounts.value = accountRes.data
    }
  } catch (error) {
    console.error(error)
  }
}

onMounted(async () => {
  // 如果没有家庭信息，尝试获取
  if (!userStore.currentFamily) {
    await userStore.fetchCurrentFamily()
  }
  loadData()
})

// 每次进入页面都刷新数据（解决从其他页面删除交易后数据不更新的问题）
onActivated(() => {
  loadData()
})

// 监听家庭变化
watch(() => userStore.currentFamily, (family) => {
  if (family?.id) {
    loadData()
  }
})

// 监听全局数据刷新事件
watch(() => dataRefreshStore.refreshVersion, () => {
  // 当其他页面触发数据变更时，自动刷新
  loadData()
})
</script>

<style lang="scss" scoped>
.dashboard {
  .stat-row {
    margin-bottom: 20px;
  }

  .stat-card {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 24px;
    background: #fff;
    border-radius: 12px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
    margin-bottom: 20px;

    .stat-content {
      .stat-label {
        font-size: 14px;
        color: #666;
        margin-bottom: 8px;
      }

      .stat-value {
        font-size: 28px;
        font-weight: 600;
        color: #333;

        &.income {
          color: #52c41a;
        }

        &.expense {
          color: #f5222d;
        }
      }
    }

    .stat-icon {
      width: 56px;
      height: 56px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;

      &.blue {
        background: rgba(24, 144, 255, 0.1);
        color: #1890ff;
      }

      &.green {
        background: rgba(82, 196, 26, 0.1);
        color: #52c41a;
      }

      &.red {
        background: rgba(245, 34, 45, 0.1);
        color: #f5222d;
      }
    }
  }

  .card {
    background: #fff;
    border-radius: 12px;
    padding: 20px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
    margin-bottom: 20px;

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16px;

      .title {
        font-size: 16px;
        font-weight: 600;
        color: #333;
      }
    }
  }

  .budget-list {
    .budget-item {
      margin-bottom: 16px;

      &:last-child {
        margin-bottom: 0;
      }

      .budget-info {
        display: flex;
        justify-content: space-between;
        margin-bottom: 8px;

        .budget-name {
          font-size: 14px;
          color: #333;
        }

        .budget-amount {
          font-size: 14px;
          color: #666;
        }
      }
    }
  }

  .quick-add {
    .quick-actions {
      display: flex;
      flex-direction: column;
      gap: 12px;

      .el-button {
        width: 100%;
        height: 48px;
        font-size: 16px;
      }
    }
  }

  .empty-state {
    padding: 20px 0;
  }
}
</style>
