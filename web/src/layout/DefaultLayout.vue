<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const isAdmin = computed(() => userStore.currentUser?.role === 'ADMIN')

function handleCommand(command: string) {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    userStore.logout()
  }
}
</script>

<template>
  <div class="layout-container">
    <header class="top-nav">
      <div class="nav-links">
        <router-link to="/" class="nav-item" :class="{ active: route.path === '/' }">首页</router-link>
        <router-link to="/training" class="nav-item" :class="{ active: route.path.startsWith('/training') || route.path.startsWith('/course') }">培训学习</router-link>
        <router-link to="/exam/0" class="nav-item" :class="{ active: route.path.startsWith('/exam') }">考试测评</router-link>
        <router-link v-if="isAdmin" to="/resources" class="nav-item" :class="{ active: route.path.startsWith('/resources') }">资源管理</router-link>
        <router-link v-if="isAdmin" to="/analytics" class="nav-item" :class="{ active: route.path.startsWith('/analytics') }">统计分析</router-link>
        <router-link v-if="isAdmin" to="/admin" class="nav-item" :class="{ active: route.path.startsWith('/admin') }">系统管理</router-link>
      </div>

      <div class="user-info">
        <el-dropdown @command="handleCommand">
          <span class="el-dropdown-link">
            个人信息 <el-icon class="el-icon--right"><arrow-down /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile" icon="User">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" icon="SwitchButton" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.layout-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.top-nav {
  height: 60px;
  background-color: #fff;
  box-shadow: 0 1px 4px rgba(0,0,0,0.05);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 40px;
  position: relative;
  z-index: 10;
}

.nav-links {
  display: flex;
  gap: 40px;
  margin-left: 100px;
}

.nav-item {
  text-decoration: none;
  color: #1f2937;
  font-size: 16px;
  padding: 18px 0;
  border-bottom: 2px solid transparent;
  transition: all 0.3s;
}

.nav-item:hover, .nav-item.active {
  color: #1e90ff;
  border-bottom-color: #1e90ff;
}

.user-info {
  margin-right: 40px;
}

.el-dropdown-link {
  cursor: pointer;
  color: #1f2937;
  display: flex;
  align-items: center;
  font-size: 16px;
}

.main-content {
  flex: 1;
  position: relative;
}
</style>
