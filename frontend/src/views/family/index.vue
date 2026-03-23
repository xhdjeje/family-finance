<template>
  <div class="family-page">
    <div class="card">
      <div class="card-header">
        <span class="title">家庭管理</span>
        <div class="header-actions">
          <el-button @click="joinDialogVisible = true">
            <el-icon><Link /></el-icon>
            加入家庭
          </el-button>
          <el-button type="primary" @click="showCreateDialog">
            <el-icon><Plus /></el-icon>
            创建家庭
          </el-button>
        </div>
      </div>

      <!-- 我加入的家庭列表 -->
      <div v-if="families.length > 0" class="family-tabs">
        <el-radio-group v-model="activeFamilyId" @change="switchFamily">
          <el-radio-button 
            v-for="f in families" 
            :key="f.id" 
            :value="f.id"
          >
            {{ f.familyName }}
            <el-tag size="small" :type="getMyRole(f.id) === 'admin' ? 'warning' : 'info'" style="margin-left: 4px">
              {{ getMyRole(f.id) === 'admin' ? '管理员' : '成员' }}
            </el-tag>
          </el-radio-button>
        </el-radio-group>
      </div>

      <!-- 当前家庭 -->
      <div v-if="currentFamily" class="current-family">
        <div class="family-info">
          <div class="family-header-row">
            <h3>{{ currentFamily.familyName }}</h3>
            <el-tag :type="myRole === 'admin' ? 'warning' : 'info'">
              我是{{ myRole === 'admin' ? '管理员' : '成员' }}
            </el-tag>
          </div>
          <p>邀请码: <el-tag type="primary">{{ currentFamily.inviteCode }}</el-tag>
            <el-button v-if="myRole === 'admin'" text type="primary" size="small" @click="copyInviteCode">
              复制邀请码
            </el-button>
            <el-popconfirm 
              v-if="isCreator" 
              title="确定删除这个家庭吗？删除后所有成员都将被移除！" 
              @confirm="handleDeleteFamily"
            >
              <template #reference>
                <el-button text type="danger" size="small">删除家庭</el-button>
              </template>
            </el-popconfirm>
          </p>
        </div>

        <!-- 家庭统计 -->
        <div class="family-statistics">
          <div class="stat-card">
            <div class="stat-label">本月总收入</div>
            <div class="stat-value income">{{ formatMoney(statistics.totalIncome) }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">本月总支出</div>
            <div class="stat-value expense">{{ formatMoney(statistics.totalExpense) }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">本月结余</div>
            <div class="stat-value" :class="statistics.balance >= 0 ? 'income' : 'expense'">{{ formatMoney(statistics.balance) }}</div>
          </div>
        </div>

        <el-divider />

        <!-- 成员支出统计 -->
        <h4>成员支出统计</h4>
        <el-table :data="statistics.memberStats" stripe>
          <el-table-column prop="nickname" label="成员" width="120">
            <template #default="{ row }">
              <span>{{ row.nickname }}</span>
              <el-tag v-if="row.userId === userStore.userInfo?.id" size="small" type="success" style="margin-left: 4px">我</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="role" label="角色" width="100">
            <template #default="{ row }">
              <el-tag :type="row.role === 'admin' ? 'warning' : 'info'" size="small">
                {{ row.role === 'admin' ? '管理员' : '成员' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="totalExpense" label="本月支出">
            <template #default="{ row }">
              <span class="expense-amount">{{ formatMoney(row.totalExpense) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="占比" width="100">
            <template #default="{ row }">
              {{ getExpensePercent(row.totalExpense) }}%
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" v-if="isAdmin">
            <template #default="{ row }">
              <el-button 
                v-if="row.role !== 'admin'" 
                text 
                type="primary" 
                size="small"
                @click="handleSetAdmin(row)"
              >
                设为管理员
              </el-button>
              <el-button 
                v-if="row.role === 'admin' && row.userId !== currentFamily.creatorId" 
                text 
                type="warning" 
                size="small"
                @click="handleSetMember(row)"
              >
                取消管理员
              </el-button>
              <el-popconfirm 
                v-if="row.userId !== currentFamily.creatorId" 
                title="确定移除该成员吗？" 
                @confirm="handleRemoveMember(row)"
              >
                <template #reference>
                  <el-button text type="danger" size="small">移除</el-button>
                </template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <el-empty v-else description="您还没有加入任何家庭" />
    </div>

    <!-- 加入家庭对话框 -->
    <el-dialog v-model="joinDialogVisible" title="加入家庭" width="400px">
      <el-form>
        <el-form-item label="邀请码">
          <el-input v-model="inviteCode" placeholder="请输入邀请码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="joinDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="handleJoin">加入</el-button>
      </template>
    </el-dialog>

    <!-- 创建家庭对话框 -->
    <el-dialog v-model="createDialogVisible" title="创建家庭" width="400px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="家庭名称" prop="familyName">
          <el-input v-model="form.familyName" placeholder="请输入家庭名称" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" rows="2" placeholder="请输入描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onActivated, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Link } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useDataRefreshStore } from '@/stores/dataRefresh'
import { familyApi } from '@/api'
import dayjs from 'dayjs'

const userStore = useUserStore()
const dataRefreshStore = useDataRefreshStore()

const families = ref([])
const activeFamilyId = ref(null)
const currentFamily = ref(null)
const joinDialogVisible = ref(false)
const createDialogVisible = ref(false)
const inviteCode = ref('')
const loading = ref(false)
const formRef = ref()

const statistics = ref({
  totalIncome: 0,
  totalExpense: 0,
  balance: 0,
  memberStats: [],
  currentUserRole: ''
})

const form = reactive({
  familyName: '',
  description: ''
})

const rules = {
  familyName: [{ required: true, message: '请输入家庭名称', trigger: 'blur' }]
}

const isAdmin = computed(() => statistics.value.currentUserRole === 'admin')
const myRole = computed(() => statistics.value.currentUserRole || 'member')
const isCreator = computed(() => currentFamily.value?.creatorId === userStore.userInfo?.id)

const formatMoney = (value) => {
  if (value == null) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
}

const getExpensePercent = (amount) => {
  const total = statistics.value.totalExpense || 0
  if (total === 0) return '0.0'
  return ((amount / total) * 100).toFixed(1)
}

const getMyRole = (familyId) => {
  const family = families.value.find(f => f.id === familyId)
  if (!family || !family.members) return 'member'
  const me = family.members.find(m => m.userId === userStore.userInfo?.id)
  return me?.role || 'member'
}

const copyInviteCode = () => {
  if (currentFamily.value?.inviteCode) {
    navigator.clipboard.writeText(currentFamily.value.inviteCode)
    ElMessage.success('邀请码已复制')
  }
}

const loadData = async () => {
  try {
    const res = await familyApi.getList()
    if (res.code === 200) {
      families.value = res.data
      if (res.data.length > 0) {
        // 默认选择第一个家庭
        if (!activeFamilyId.value) {
          activeFamilyId.value = res.data[0].id
        }
        switchFamily(activeFamilyId.value)
      }
    }
  } catch (error) {
    console.error(error)
  }
}

const switchFamily = (familyId) => {
  const family = families.value.find(f => f.id === familyId)
  if (family) {
    currentFamily.value = family
    userStore.setCurrentFamily(family)
    loadStatistics()
  }
}

const loadStatistics = async () => {
  if (!currentFamily.value) return
  
  const now = dayjs()
  const startDate = now.startOf('month').format('YYYY-MM-DD')
  const endDate = now.endOf('month').format('YYYY-MM-DD')

  try {
    const res = await familyApi.getStatistics(currentFamily.value.id, startDate, endDate)
    if (res.code === 200) {
      statistics.value = res.data
    }
  } catch (error) {
    console.error(error)
  }
}

const showCreateDialog = () => {
  Object.assign(form, { familyName: '', description: '' })
  createDialogVisible.value = true
}

const handleCreate = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const res = await familyApi.create(form)
    if (res.code === 200) {
      ElMessage.success('创建成功')
      createDialogVisible.value = false
      loadData()
    }
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleJoin = async () => {
  if (!inviteCode.value) {
    ElMessage.warning('请输入邀请码')
    return
  }

  loading.value = true
  try {
    const res = await familyApi.join(inviteCode.value)
    if (res.code === 200) {
      ElMessage.success('加入成功')
      joinDialogVisible.value = false
      loadData()
    }
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleSetAdmin = async (row) => {
  try {
    const res = await familyApi.updateMemberRole(currentFamily.value.id, row.memberId, 'admin')
    if (res.code === 200) {
      ElMessage.success('设置成功')
      loadStatistics()
    }
  } catch (error) {
    console.error(error)
  }
}

const handleSetMember = async (row) => {
  try {
    const res = await familyApi.updateMemberRole(currentFamily.value.id, row.memberId, 'member')
    if (res.code === 200) {
      ElMessage.success('设置成功')
      loadStatistics()
    }
  } catch (error) {
    console.error(error)
  }
}

const handleRemoveMember = async (row) => {
  try {
    const res = await familyApi.removeMember(currentFamily.value.id, row.memberId)
    if (res.code === 200) {
      ElMessage.success('移除成功')
      loadStatistics()
    }
  } catch (error) {
    console.error(error)
  }
}

const handleDeleteFamily = async () => {
  try {
    const res = await familyApi.delete(currentFamily.value.id)
    if (res.code === 200) {
      ElMessage.success('家庭已删除')
      currentFamily.value = null
      activeFamilyId.value = null
      userStore.setCurrentFamily(null)
      loadData()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadData()
})

onActivated(() => {
  loadData()
})

// 监听全局数据刷新事件
watch(() => dataRefreshStore.refreshVersion, () => {
  loadStatistics()
})
</script>

<style lang="scss" scoped>
.family-page {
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

      .header-actions {
        display: flex;
        gap: 12px;
      }
    }
  }

  .family-tabs {
    margin-bottom: 20px;

    :deep(.el-radio-group) {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    :deep(.el-radio-button__inner) {
      display: flex;
      align-items: center;
      padding: 8px 16px;
    }
  }

  .current-family {
    .family-info {
      .family-header-row {
        display: flex;
        align-items: center;
        gap: 12px;
        margin-bottom: 8px;

        h3 {
          font-size: 20px;
          color: #333;
          margin: 0;
        }
      }

      p {
        color: #666;
        display: flex;
        align-items: center;
        gap: 8px;
      }
    }

    h4 {
      font-size: 16px;
      color: #333;
      margin-bottom: 12px;
    }
  }

  .family-statistics {
    display: flex;
    gap: 20px;
    margin: 20px 0;

    .stat-card {
      flex: 1;
      background: #f5f7fa;
      border-radius: 8px;
      padding: 16px;
      text-align: center;

      .stat-label {
        font-size: 14px;
        color: #666;
        margin-bottom: 8px;
      }

      .stat-value {
        font-size: 24px;
        font-weight: 600;

        &.income {
          color: #52c41a;
        }

        &.expense {
          color: #f5222d;
        }
      }
    }
  }

  .expense-amount {
    color: #f5222d;
    font-weight: 600;
  }
}
</style>
