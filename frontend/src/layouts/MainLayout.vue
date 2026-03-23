<template>
  <el-container class="main-layout">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="aside">
      <div class="logo">
        <el-icon :size="28"><Wallet /></el-icon>
        <span v-show="!isCollapse" class="logo-text">家庭财务</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        class="menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <template #title>首页</template>
        </el-menu-item>
        <el-menu-item index="/transaction/new">
          <el-icon><Plus /></el-icon>
          <template #title>记一笔</template>
        </el-menu-item>
        <el-menu-item index="/transactions">
          <el-icon><List /></el-icon>
          <template #title>交易记录</template>
        </el-menu-item>
        <el-menu-item index="/accounts">
          <el-icon><CreditCard /></el-icon>
          <template #title>账户管理</template>
        </el-menu-item>
        <el-menu-item index="/budgets">
          <el-icon><DataLine /></el-icon>
          <template #title>预算管理</template>
        </el-menu-item>
        <el-menu-item index="/statistics">
          <el-icon><TrendCharts /></el-icon>
          <template #title>统计分析</template>
        </el-menu-item>
        <el-menu-item index="/family">
          <el-icon><UserFilled /></el-icon>
          <template #title>家庭管理</template>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :src="userStore.userInfo?.avatar">
                {{ userStore.userInfo?.nickname?.charAt(0) }}
              </el-avatar>
              <span class="username">{{ userStore.userInfo?.nickname }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人设置</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="main">
        <router-view v-slot="{ Component }">
          <keep-alive>
            <component :is="Component" />
          </keep-alive>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElNotification } from 'element-plus'
import websocket from '@/utils/websocket'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isCollapse = ref(false)
const activeMenu = computed(() => route.path)

const handleCommand = (command) => {
  if (command === 'logout') {
    websocket.disconnect()
    userStore.logout()
  } else if (command === 'profile') {
    // 跳转到个人设置页面
  }
}

// WebSocket实时协同
const initWebSocket = () => {
  const familyId = userStore.currentFamily?.id
  const token = userStore.token
  
  if (familyId && token) {
    websocket.connect(familyId, token)
    
    // 监听交易更新
    websocket.on('transaction_update', (data) => {
      ElNotification({
        title: '交易更新',
        message: '有新的交易记录产生',
        type: 'info'
      })
    })
    
    // 监听预算预警
    websocket.on('budget_alert', (data) => {
      ElNotification({
        title: '预算预警',
        message: data.message || '预算已接近上限',
        type: 'warning'
      })
    })
    
    // 监听成员加入
    websocket.on('member_join', (data) => {
      ElNotification({
        title: '成员变动',
        message: '有新成员加入家庭',
        type: 'success'
      })
    })
  }
}

watch(() => userStore.currentFamily, (family) => {
  if (family?.id) {
    initWebSocket()
  }
}, { immediate: true })

onMounted(async () => {
  // 如果没有家庭信息，尝试获取
  if (userStore.isLoggedIn && !userStore.currentFamily) {
    await userStore.fetchCurrentFamily()
  }
  initWebSocket()
})

onUnmounted(() => {
  websocket.disconnect()
})
</script>

<style lang="scss" scoped>
.main-layout {
  height: 100vh;
}

.aside {
  background: #001529;
  transition: width 0.3s;
  
  .logo {
    height: 60px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    font-size: 18px;
    font-weight: bold;
    
    .logo-text {
      margin-left: 10px;
    }
  }
  
  .menu {
    border-right: none;
    background: transparent;
    
    :deep(.el-menu-item) {
      color: rgba(255, 255, 255, 0.65);
      
      &:hover {
        background: rgba(255, 255, 255, 0.08);
        color: #fff;
      }
      
      &.is-active {
        background: #1890ff;
        color: #fff;
      }
    }
  }
}

.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  
  .collapse-btn {
    font-size: 20px;
    cursor: pointer;
    color: #666;
    
    &:hover {
      color: #1890ff;
    }
  }
  
  .user-info {
    display: flex;
    align-items: center;
    cursor: pointer;
    
    .username {
      margin: 0 8px;
      color: #333;
    }
  }
}

.main {
  background: #f5f7fa;
  padding: 20px;
  overflow-y: auto;
}
</style>
