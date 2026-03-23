<template>
  <div class="account-page">
    <div class="card">
      <div class="card-header">
        <span class="title">账户管理</span>
        <el-button type="primary" @click="showDialog()">
          <el-icon><Plus /></el-icon>
          添加账户
        </el-button>
      </div>

      <el-row :gutter="20">
        <el-col v-for="account in accounts" :key="account.id" :xs="24" :sm="12" :md="8" :lg="6">
          <div class="account-card" @click="showDialog(account)">
            <div class="account-icon">
              <el-icon :size="32"><CreditCard /></el-icon>
            </div>
            <div class="account-info">
              <div class="account-name">{{ account.name }}</div>
              <div class="account-type">{{ getTypeName(account.type) }}</div>
              <div class="account-balance" :class="account.balance >= 0 ? 'positive' : 'negative'">
                {{ formatMoney(account.balance) }}
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 添加/编辑账户对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑账户' : '添加账户'" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="账户名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入账户名称" />
        </el-form-item>
        <el-form-item label="账户类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择账户类型" style="width: 100%">
            <el-option label="现金" value="cash" />
            <el-option label="储蓄卡" value="debit" />
            <el-option label="信用卡" value="credit" />
            <el-option label="电子钱包" value="wallet" />
            <el-option label="投资账户" value="invest" />
          </el-select>
        </el-form-item>
        <el-form-item label="初始余额" prop="balance">
          <el-input-number v-model="form.balance" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.description" type="textarea" rows="2" placeholder="请输入备注" />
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
import { accountApi } from '@/api'

const userStore = useUserStore()
const dataRefreshStore = useDataRefreshStore()

const accounts = ref([])
const dialogVisible = ref(false)
const loading = ref(false)
const isEdit = ref(false)
const formRef = ref()

const form = reactive({
  id: null,
  name: '',
  type: 'cash',
  balance: 0,
  description: ''
})

const rules = {
  name: [{ required: true, message: '请输入账户名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择账户类型', trigger: 'change' }]
}

const formatMoney = (value) => {
  if (value == null) return '¥0.00'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
}

const getTypeName = (type) => {
  const types = { cash: '现金', debit: '储蓄卡', credit: '信用卡', wallet: '电子钱包', invest: '投资账户' }
  return types[type] || type
}

const loadData = async () => {
  const familyId = userStore.currentFamily?.id
  if (!familyId) return
  
  try {
    const res = await accountApi.getList(familyId)
    if (res.code === 200) {
      accounts.value = res.data
    }
  } catch (error) {
    console.error(error)
  }
}

const showDialog = (account = null) => {
  isEdit.value = !!account
  if (account) {
    Object.assign(form, account)
  } else {
    Object.assign(form, { id: null, name: '', type: 'cash', balance: 0, description: '' })
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const familyId = userStore.currentFamily?.id
  loading.value = true

  try {
    if (isEdit.value) {
      await accountApi.update(form.id, form, familyId)
      ElMessage.success('修改成功')
    } else {
      await accountApi.create(form, familyId)
      ElMessage.success('添加成功')
    }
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
.account-page {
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

  .account-card {
    background: linear-gradient(135deg, #1890ff 0%, #096dd9 100%);
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 20px;
    color: #fff;
    cursor: pointer;
    transition: transform 0.2s;

    &:hover {
      transform: translateY(-4px);
    }

    .account-icon {
      margin-bottom: 12px;
    }

    .account-info {
      .account-name {
        font-size: 16px;
        font-weight: 600;
        margin-bottom: 4px;
      }

      .account-type {
        font-size: 12px;
        opacity: 0.8;
        margin-bottom: 8px;
      }

      .account-balance {
        font-size: 24px;
        font-weight: bold;
      }
    }
  }
}
</style>
