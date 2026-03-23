<template>
  <div class="transaction-page">
    <div class="card">
      <div class="card-header">
        <span class="title">交易记录</span>
        <el-button type="primary" @click="$router.push('/transaction/new')">
          <el-icon><Plus /></el-icon>
          记一笔
        </el-button>
      </div>
      
      <!-- 筛选条件 -->
      <el-form :inline="true" class="filter-form">
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            @change="loadData"
          />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="filterType" placeholder="全部" clearable @change="loadData">
            <el-option label="收入" value="income" />
            <el-option label="支出" value="expense" />
            <el-option label="转账" value="transfer" />
          </el-select>
        </el-form-item>
      </el-form>

      <!-- 交易列表 -->
      <el-table :data="transactions" v-loading="loading" stripe>
        <el-table-column prop="transactionDate" label="日期" width="120" />
        <el-table-column prop="type" label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="getTypeTag(row.type)">{{ getTypeName(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="120">
          <template #default="{ row }">
            <span :class="row.type === 'income' ? 'text-success' : row.type === 'expense' ? 'text-danger' : ''">
              {{ row.type === 'expense' ? '-' : '' }}{{ formatMoney(row.amount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="100" />
        <el-table-column prop="description" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column prop="merchant" label="商家" width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-popconfirm title="确定删除这条记录吗？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button text type="danger" :loading="deleteLoading">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadData"
        @current-change="loadData"
        class="pagination"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useDataRefreshStore } from '@/stores/dataRefresh'
import { transactionApi, accountApi, budgetApi } from '@/api'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()
const dataRefreshStore = useDataRefreshStore()

const loading = ref(false)
const deleteLoading = ref(false) // 删除操作加载状态
const transactions = ref([])
const dateRange = ref([])
const filterType = ref('')

const pagination = reactive({
  page: 1,
  size: 20,
  total: 0
})

const formatMoney = (value) => {
  if (value == null) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
}

const getTypeTag = (type) => {
  switch (type) {
    case 'income': return 'success'
    case 'expense': return 'danger'
    case 'transfer': return 'warning'
    default: return ''
  }
}

const getTypeName = (type) => {
  switch (type) {
    case 'income': return '收入'
    case 'expense': return '支出'
    case 'transfer': return '转账'
    default: return type
  }
}

const loadData = async () => {
  const familyId = userStore.currentFamily?.id
  if (!familyId) return

  loading.value = true
  try {
    const params = {
      familyId,
      page: pagination.page,
      size: pagination.size
    }
    
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    
    if (filterType.value) {
      params.type = filterType.value
    }

    const res = await transactionApi.getList(params)
    if (res.code === 200) {
      transactions.value = res.data.records
      pagination.total = res.data.total
    }
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleEdit = (row) => {
  router.push({ path: '/transaction/new', query: { id: row.id } })
}

const handleDelete = async (id) => {
  if (deleteLoading.value) return // 防止重复点击
  
  const familyId = userStore.currentFamily?.id
  deleteLoading.value = true
  try {
    const res = await transactionApi.delete(id, familyId)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      // 刷新交易列表
      await loadData()
      // 触发全局数据刷新（通知 Dashboard 等页面）
      dataRefreshStore.onTransactionChange('delete')
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('删除失败')
  } finally {
    deleteLoading.value = false
  }
}

onMounted(() => {
  loadData()
})

// 每次进入页面都刷新数据
onActivated(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
.transaction-page {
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

  .filter-form {
    margin-bottom: 20px;
  }

  .text-success {
    color: #52c41a;
  }

  .text-danger {
    color: #f5222d;
  }

  .pagination {
    margin-top: 20px;
    justify-content: flex-end;
  }
}
</style>
