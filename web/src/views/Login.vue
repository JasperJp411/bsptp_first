<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http, useUserStore } from '../store/user'

const router = useRouter()
const userStore = useUserStore()

const loginMode = ref<'account' | 'email'>('account')
const loading = ref(false)

const form = reactive({
  username: 'zhangsan',
  password: 'User@123',
  email: '',
  code: ''
})

async function handleLogin() {
  loading.value = true
  try {
    if (loginMode.value === 'account') {
      const { data } = await http.post('/auth/login', {
        username: form.username,
        password: form.password
      })
      userStore.setToken(data.token)
      userStore.currentUser = data.user
    } else {
      // TODO: email login API
      ElMessage.warning('邮箱登录暂未实现')
      loading.value = false
      return
    }
    
    ElMessage.success('登录成功')
    router.push('/')
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-container">
    <div class="left-panel">
      <div class="left-content">
        <h2>在同一个地方，学习、成长，<br/>让你和团队守护健康更有力量</h2>
      </div>
    </div>
    <div class="right-panel">
      <div class="login-box">
        <h1>登录你的账户</h1>
        <div class="register-link">
          没有账户？ <el-button link type="primary" @click="router.push('/register')">注册 ></el-button>
        </div>

        <div class="tabs">
          <span :class="{ active: loginMode === 'email' }" @click="loginMode = 'email'">邮箱验证码登录</span>
          <span :class="{ active: loginMode === 'account' }" @click="loginMode = 'account'">账号密码登录</span>
        </div>

        <div v-if="loginMode === 'account'" class="form-area">
          <el-input 
            v-model="form.username" 
            placeholder="输入账号" 
            size="large" 
            prefix-icon="User"
            class="mb-4" 
          />
          <el-input 
            v-model="form.password" 
            type="password" 
            placeholder="输入密码" 
            size="large" 
            prefix-icon="Lock"
            show-password
            class="mb-6"
            @keyup.enter="handleLogin"
          />
        </div>

        <div v-else class="form-area">
          <el-input 
            v-model="form.email" 
            placeholder="输入邮箱" 
            size="large" 
            prefix-icon="Message"
            class="mb-4" 
          />
          <div class="code-input mb-6">
            <el-input 
              v-model="form.code" 
              placeholder="输入验证码" 
              size="large" 
              prefix-icon="Key"
            />
            <el-button size="large">获取验证码</el-button>
          </div>
        </div>

        <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="handleLogin">
          登录
        </el-button>

        <div class="warning-tip mt-6">
          <el-icon color="#E6A23C" class="mr-1"><Warning /></el-icon>
          <span>连续5次登录失败，将锁定30分钟！</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-container {
  display: flex;
  height: 100vh;
  background: url('https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=1920&q=80') no-repeat center/cover;
}

.left-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding-right: 100px;
}

.left-content h2 {
  font-size: 32px;
  color: #1f2937;
  line-height: 1.6;
  font-weight: 500;
  text-shadow: 0 0 20px rgba(255,255,255,0.8);
}

.right-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  padding-left: 100px;
}

.login-box {
  width: 420px;
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(10px);
  padding: 40px;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0,0,0,0.1);
}

.login-box h1 {
  font-size: 32px;
  margin: 0 0 10px 0;
  color: #111827;
}

.register-link {
  font-size: 14px;
  color: #6b7280;
  margin-bottom: 40px;
}

.tabs {
  display: flex;
  gap: 24px;
  margin-bottom: 30px;
  border-bottom: 1px solid #e5e7eb;
  padding-bottom: 12px;
}

.tabs span {
  font-size: 16px;
  color: #6b7280;
  cursor: pointer;
  transition: all 0.3s;
}

.tabs span.active {
  color: #1f2937;
  font-weight: 600;
}

.mb-4 {
  margin-bottom: 16px;
}

.mb-6 {
  margin-bottom: 24px;
}

.mt-6 {
  margin-top: 24px;
}

.mr-1 {
  margin-right: 4px;
}

.code-input {
  display: flex;
  gap: 12px;
}

.submit-btn {
  width: 100%;
  font-size: 16px;
  background-color: #1e90ff;
  border-color: #1e90ff;
}

.warning-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #E6A23C;
  font-size: 14px;
}
</style>
