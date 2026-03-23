import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useDataRefreshStore = defineStore('dataRefresh', () => {
  // 刷新版本号，每次数据变更时递增
  const refreshVersion = ref(0)
  
  // 最后更新时间
  const lastUpdateTime = ref(Date.now())

  // 触发全局数据刷新
  function triggerRefresh(source = 'unknown') {
    refreshVersion.value++
    lastUpdateTime.value = Date.now()
    console.log(`[DataRefresh] 触发刷新 v${refreshVersion.value}, 来源: ${source}`)
  }

  // 交易变更
  function onTransactionChange(action = 'unknown') {
    triggerRefresh(`transaction:${action}`)
  }

  // 账户变更
  function onAccountChange(action = 'unknown') {
    triggerRefresh(`account:${action}`)
  }

  // 预算变更
  function onBudgetChange(action = 'unknown') {
    triggerRefresh(`budget:${action}`)
  }

  return {
    refreshVersion,
    lastUpdateTime,
    triggerRefresh,
    onTransactionChange,
    onAccountChange,
    onBudgetChange
  }
})
