<template>
  <div class="new-transaction-page">
    <div class="card">
      <div class="card-header">
        <span class="title">{{ isEdit ? '编辑交易' : '记一笔' }}</span>
      </div>

      <!-- 类型切换 -->
      <div class="type-tabs">
        <el-radio-group v-model="form.type" size="large">
          <el-radio-button label="expense">支出</el-radio-button>
          <el-radio-button label="income">收入</el-radio-button>
          <el-radio-button label="transfer">转账</el-radio-button>
        </el-radio-group>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" class="transaction-form">
        <el-form-item label="金额" prop="amount">
          <el-input-number v-model="form.amount" :precision="2" :min="0" size="large" class="amount-input" />
        </el-form-item>

        <el-form-item label="日期" prop="transactionDate">
          <el-date-picker v-model="form.transactionDate" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>

        <el-form-item label="账户" prop="fromAccountId">
          <el-select v-model="form.fromAccountId" placeholder="选择账户" style="width: 100%">
            <el-option v-for="acc in accounts" :key="acc.id" :label="acc.name" :value="acc.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="form.type === 'transfer'" label="转入账户" prop="toAccountId">
          <el-select v-model="form.toAccountId" placeholder="选择转入账户" style="width: 100%">
            <el-option v-for="acc in accounts" :key="acc.id" :label="acc.name" :value="acc.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="form.type !== 'transfer'" label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="选择分类" style="width: 100%">
            <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="form.description" placeholder="请输入备注" />
        </el-form-item>

        <el-form-item label="商家">
          <el-input v-model="form.merchant" placeholder="请输入商家名称" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" :loading="loading" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '保存' }}
          </el-button>
          <el-button size="large" @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useDataRefreshStore } from '@/stores/dataRefresh'
import { transactionApi, accountApi, categoryApi } from '@/api'
import dayjs from 'dayjs'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const dataRefreshStore = useDataRefreshStore()

const formRef = ref()
const loading = ref(false)
const accounts = ref([])
const categories = ref([])

const isEdit = computed(() => !!route.query.id)

const form = reactive({
  type: 'expense',
  amount: 0,
  transactionDate: dayjs().format('YYYY-MM-DD'),
  fromAccountId: null,
  toAccountId: null,
  categoryId: null,
  description: '',
  merchant: ''
})

const rules = {
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
  transactionDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  fromAccountId: [{ required: true, message: '请选择账户', trigger: 'change' }]
}

watch(() => form.type, async () => {
  if (form.type !== 'transfer') {
    await loadCategories()
  }
})

const loadAccounts = async () => {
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

const loadCategories = async () => {
  const familyId = userStore.currentFamily?.id
  const type = form.type === 'expense' ? 'expense' : 'income'
  
  try {
    const res = await categoryApi.getList(familyId, type)
    if (res.code === 200) {
      categories.value = res.data
    }
  } catch (error) {
    console.error(error)
  }
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const familyId = userStore.currentFamily?.id
  loading.value = true

  try {
    if (isEdit.value) {
      await transactionApi.update(route.query.id, form, familyId)
      ElMessage.success('修改成功')
      dataRefreshStore.onTransactionChange('update')
    } else {
      await transactionApi.create(form, familyId)
      ElMessage.success('保存成功')
      dataRefreshStore.onTransactionChange('create')
    }
    router.push('/transactions')
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadAccounts()
  await loadCategories()
})
</script>

<style lang="scss" scoped>
.new-transaction-page {
  max-width: 600px;
  margin: 0 auto;

  .card {
    background: #fff;
    border-radius: 12px;
    padding: 24px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);

    .card-header {
      margin-bottom: 24px;

      .title {
        font-size: 20px;
        font-weight: 600;
        color: #333;
      }
    }
  }

  .type-tabs {
    margin-bottom: 24px;
    text-align: center;

    :deep(.el-radio-button__inner) {
      padding: 12px 32px;
    }
  }

  .transaction-form {
    .amount-input {
      width: 100%;

      :deep(.el-input__inner) {
        font-size: 24px;
        font-weight: 600;
      }
    }
  }
}
</style>
