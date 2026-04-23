<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '../store/user'

const router = useRouter()
const loading = ref(false)

const form = reactive({
  fullName: '',
  email: '',
  institution: '',
  positionType: '',
  title: '',
  experience: '',
  phone: '',
  password: ''
})

async function handleRegister() {
  if (!form.fullName || !form.email || !form.institution || !form.positionType || !form.password) {
    ElMessage.warning('必填信息不允许为空！')
    return
  }
  loading.value = true
  try {
    await http.post('/auth/register', form)
    ElMessage.success('注册成功，账号已可直接登录')
    router.push('/login')
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '注册失败')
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
        <h1>注册你的账户</h1>
        <div class="register-link">
          已有账户？ <el-button link type="primary" @click="router.push('/login')">前去登录 ></el-button>
        </div>

        <el-form :model="form" label-width="80px" label-position="left">
          <el-form-item label="姓名 *" class="mb-4">
            <el-input v-model="form.fullName" size="large" />
          </el-form-item>
          <el-form-item label="邮箱 *" class="mb-4">
            <el-input v-model="form.email" size="large" />
          </el-form-item>
          <el-form-item label="所属机构 *" class="mb-4">
            <el-input v-model="form.institution" size="large" />
          </el-form-item>
          <el-form-item label="岗位类型 *" class="mb-4">
            <el-input v-model="form.positionType" size="large" />
          </el-form-item>
          <el-form-item label="职称" class="mb-4">
            <el-input v-model="form.title" size="large" />
          </el-form-item>
          <el-form-item label="手机号" class="mb-4">
            <el-input v-model="form.phone" size="large" />
          </el-form-item>
          <el-form-item label="密码 *" class="mb-4">
            <el-input v-model="form.password" size="large" show-password />
          </el-form-item>
          <el-form-item label="工作年限" class="mb-6">
            <el-input v-model="form.experience" size="large" />
          </el-form-item>

          <el-button type="primary" size="large" class="submit-btn" :loading="loading" @click="handleRegister">
            立即注册
          </el-button>
        </el-form>

        <div class="warning-tip mt-6">
          <el-icon color="#E6A23C" class="mr-1"><Warning /></el-icon>
          <span>注册完成后即可直接登录学习</span>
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
  width: 460px;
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
  margin-bottom: 30px;
}

.mb-4 {
  margin-bottom: 16px;
}

.mb-6 {
  margin-bottom: 30px;
}

.mt-6 {
  margin-top: 20px;
}

.mr-1 {
  margin-right: 4px;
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

:deep(.el-form-item__label) {
  font-size: 15px;
  color: #1f2937;
}
</style>
