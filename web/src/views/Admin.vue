<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../store/user'

type AdminUser = {
  id: number
  username: string
  fullName: string
  role: string
  email: string
  institution: string
  positionType: string
  title?: string | null
  experience?: string | null
  phone?: string | null
  status: string
  rejectReason?: string | null
  createdAt: string
}

type AdminUserLearningItem = {
  courseId: number
  courseName: string
  courseType: string
  progress: number
  status: string
  examScore?: number | null
  examPassed: boolean
}

type AdminUserDetail = AdminUser & {
  learningCourses: AdminUserLearningItem[]
}

type CreateUserForm = {
  username: string
  fullName: string
  email: string
  role: string
  institution: string
  positionType: string
  title: string
  experience: string
  phone: string
  password: string
}

type UpdateUserForm = {
  fullName: string
  email: string
  role: string
  institution: string
  positionType: string
  title: string
  experience: string
  phone: string
  status: string
  rejectReason: string
}

const users = ref<AdminUser[]>([])
const selectedRows = ref<AdminUser[]>([])
const activeRole = ref('USER')
const statusFilter = ref('')
const searchQuery = ref('')
const loading = ref(false)
const createDialogVisible = ref(false)
const editDialogVisible = ref(false)
const detailDrawerVisible = ref(false)
const currentUser = ref<AdminUser | null>(null)
const currentUserDetail = ref<AdminUserDetail | null>(null)
const submitting = ref(false)

const createForm = reactive<CreateUserForm>({
  username: '',
  fullName: '',
  email: '',
  role: 'USER',
  institution: '',
  positionType: '',
  title: '',
  experience: '',
  phone: '',
  password: 'User@123',
})

const editForm = reactive<UpdateUserForm>({
  fullName: '',
  email: '',
  role: 'USER',
  institution: '',
  positionType: '',
  title: '',
  experience: '',
  phone: '',
  status: 'APPROVED',
  rejectReason: '',
})

const filteredUsers = computed(() => {
  const keyword = searchQuery.value.trim().toLowerCase()
  if (!keyword) return users.value
  return users.value.filter((user) =>
    [user.fullName, user.username, user.email, user.institution, user.positionType]
      .filter(Boolean)
      .some((field) => field.toLowerCase().includes(keyword)),
  )
})

function formatDate(value: string) {
  return new Date(value).toLocaleString()
}

function resetCreateForm() {
  createForm.username = ''
  createForm.fullName = ''
  createForm.email = ''
  createForm.role = activeRole.value
  createForm.institution = ''
  createForm.positionType = ''
  createForm.title = ''
  createForm.experience = ''
  createForm.phone = ''
  createForm.password = 'User@123'
}

function fillEditForm(user: AdminUser) {
  editForm.fullName = user.fullName
  editForm.email = user.email
  editForm.role = user.role
  editForm.institution = user.institution || ''
  editForm.positionType = user.positionType || ''
  editForm.title = user.title || ''
  editForm.experience = user.experience || ''
  editForm.phone = user.phone || ''
  editForm.status = user.status
  editForm.rejectReason = user.rejectReason || ''
}

async function fetchUsers() {
  loading.value = true
  try {
    const { data } = await http.get<AdminUser[]>('/admin/users', {
      params: {
        role: activeRole.value,
        status: statusFilter.value || undefined,
      },
    })
    users.value = data
  } finally {
    loading.value = false
  }
}

async function toggleFreeze(user: AdminUser, frozen = user.status !== 'FROZEN') {
  try {
    await http.patch(`/admin/users/${user.id}/freeze`, { frozen })
    ElMessage.success(frozen ? '已冻结用户' : '已解冻用户')
    await fetchUsers()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  }
}

async function reviewUser(user: AdminUser, status: 'APPROVED' | 'REJECTED') {
  try {
    await http.patch(`/admin/users/${user.id}/review`, {
      status,
      rejectReason: status === 'REJECTED' ? '管理员审核驳回，请补充信息后重新申请' : '',
    })
    ElMessage.success(status === 'APPROVED' ? '审核已通过' : '已驳回申请')
    await fetchUsers()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '审核失败')
  }
}

async function batchFreeze(frozen: boolean) {
  if (!selectedRows.value.length) {
    ElMessage.warning('请先选择用户')
    return
  }
  await ElMessageBox.confirm(
    `确认对已选中的 ${selectedRows.value.length} 个用户执行${frozen ? '冻结' : '解冻'}操作吗？`,
    '批量操作确认',
    { type: 'warning' },
  )
  await Promise.all(selectedRows.value.map((user) => http.patch(`/admin/users/${user.id}/freeze`, { frozen })))
  ElMessage.success('批量操作完成')
  await fetchUsers()
}

function openCreateDialog() {
  resetCreateForm()
  createDialogVisible.value = true
}

function openDetail(user: AdminUser) {
  currentUser.value = user
  currentUserDetail.value = null
  detailDrawerVisible.value = true
  void fetchUserDetail(user.id)
}

function openEdit(user: AdminUser) {
  currentUser.value = user
  fillEditForm(user)
  editDialogVisible.value = true
}

async function submitCreate() {
  submitting.value = true
  try {
    await http.post('/admin/users', createForm)
    ElMessage.success('用户已创建')
    createDialogVisible.value = false
    await fetchUsers()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '创建失败')
  } finally {
    submitting.value = false
  }
}

async function submitEdit() {
  if (!currentUser.value) return
  submitting.value = true
  try {
    await http.put(`/admin/users/${currentUser.value.id}`, editForm)
    ElMessage.success('用户信息已更新')
    editDialogVisible.value = false
    await fetchUsers()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '更新失败')
  } finally {
    submitting.value = false
  }
}

async function fetchUserDetail(userId: number) {
  try {
    const { data } = await http.get<AdminUserDetail>(`/admin/users/${userId}`)
    currentUserDetail.value = data
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '加载用户详情失败')
  }
}

function getRoleLabel(role: string) {
  return role === 'ADMIN' ? '管理员' : '基层员工'
}

function getStatusLabel(status: string) {
  const map: Record<string, string> = {
    'Completed': '已完成',
    'Pending Exam': '待考试',
    'Exam Not Passed': '考试未通过',
    'Learning': '学习中',
    'Not Started': '未开始',
    'Not Enrolled': '未报名',
  }
  return map[status] || status
}

onMounted(fetchUsers)
</script>

<template>
  <div class="admin-container">
    <div class="top-bar">
      <div class="toolbar-row">
        <div class="role-switch">
          <span class="label">用户分类</span>
          <span class="role-tab" :class="{ active: activeRole === 'USER' }" @click="activeRole = 'USER'; fetchUsers()">基层卫生人员</span>
          <span class="role-tab" :class="{ active: activeRole === 'ADMIN' }" @click="activeRole = 'ADMIN'; fetchUsers()">管理员</span>
        </div>

        <div class="search-bar">
          <el-input
            v-model="searchQuery"
            placeholder="按姓名、账号、邮箱或机构搜索"
            clearable
            style="width: 280px"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>
      </div>

      <div class="toolbar-row secondary">
        <div class="filter-group">
          <span class="label">审核状态</span>
          <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 180px" @change="fetchUsers">
            <el-option label="待审核" value="PENDING" />
            <el-option label="已通过" value="APPROVED" />
            <el-option label="已驳回" value="REJECTED" />
            <el-option label="已冻结" value="FROZEN" />
          </el-select>
        </div>

        <div class="summary-tip">
          当前共 {{ filteredUsers.length }} 名用户，已选 {{ selectedRows.length }} 名
        </div>
      </div>
    </div>

    <div class="main-layout">
      <aside class="sidebar">
        <div class="sidebar-title">功能选项</div>
        <el-button type="primary" plain class="menu-btn" @click="openCreateDialog">
          <el-icon><UserFilled /></el-icon>
          用户新增
        </el-button>
        <el-button plain class="menu-btn" @click="batchFreeze(true)">
          <el-icon><Lock /></el-icon>
          批量冻结
        </el-button>
        <el-button plain class="menu-btn" @click="batchFreeze(false)">
          <el-icon><Unlock /></el-icon>
          批量解冻
        </el-button>
        <el-alert
          class="sidebar-note"
          type="info"
          :closable="false"
          title="演示版已支持新增、审核、编辑、详情和批量冻结。"
        />
      </aside>

      <section class="content-area">
        <div class="list-title">用户列表</div>

        <el-table
          v-loading="loading"
          :data="filteredUsers"
          style="width: 100%"
          @selection-change="selectedRows = $event"
          :header-cell-style="{ background: 'transparent', color: '#1f2937', fontWeight: '600' }"
        >
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column type="index" label="序号" width="70" align="center" />
          <el-table-column prop="fullName" label="姓名" min-width="110" />
          <el-table-column prop="username" label="账号" min-width="120" />
          <el-table-column prop="email" label="邮箱" min-width="190" />
          <el-table-column prop="institution" label="所属机构" min-width="180" />
          <el-table-column prop="positionType" label="岗位" min-width="120" />
          <el-table-column label="角色" width="120" align="center">
            <template #default="{ row }">
              {{ getRoleLabel(row.role) }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'APPROVED' ? 'success' : row.status === 'PENDING' ? 'warning' : row.status === 'FROZEN' ? 'danger' : 'info'">
                {{ row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="180">
            <template #default="{ row }">
              {{ formatDate(row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column label="更多操作" min-width="280" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-divider direction="vertical" />
              <el-button link type="primary" @click="toggleFreeze(row)">
                {{ row.status === 'FROZEN' ? '解冻' : '冻结' }}
              </el-button>
              <template v-if="row.status === 'PENDING'">
                <el-divider direction="vertical" />
                <el-button link type="success" @click="reviewUser(row, 'APPROVED')">通过</el-button>
                <el-divider direction="vertical" />
                <el-button link type="danger" @click="reviewUser(row, 'REJECTED')">驳回</el-button>
              </template>
              <el-divider direction="vertical" />
              <el-button link type="info" @click="openDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>
    </div>

    <el-dialog v-model="createDialogVisible" title="新增用户" width="640px">
      <el-form label-width="92px">
        <div class="dialog-grid">
          <el-form-item label="账号">
            <el-input v-model="createForm.username" />
          </el-form-item>
          <el-form-item label="姓名">
            <el-input v-model="createForm.fullName" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="createForm.email" />
          </el-form-item>
          <el-form-item label="角色">
            <el-select v-model="createForm.role">
              <el-option label="基层卫生人员" value="USER" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
          <el-form-item label="机构">
            <el-input v-model="createForm.institution" />
          </el-form-item>
          <el-form-item label="岗位">
            <el-input v-model="createForm.positionType" />
          </el-form-item>
          <el-form-item label="职称">
            <el-input v-model="createForm.title" />
          </el-form-item>
          <el-form-item label="经验">
            <el-input v-model="createForm.experience" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="createForm.phone" />
          </el-form-item>
          <el-form-item label="初始密码">
            <el-input v-model="createForm.password" show-password />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">确认创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑用户" width="640px">
      <el-form label-width="92px">
        <div class="dialog-grid">
          <el-form-item label="姓名">
            <el-input v-model="editForm.fullName" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="editForm.email" />
          </el-form-item>
          <el-form-item label="角色">
            <el-select v-model="editForm.role">
              <el-option label="基层员工" value="USER" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
          <el-form-item label="机构">
            <el-input v-model="editForm.institution" />
          </el-form-item>
          <el-form-item label="岗位">
            <el-input v-model="editForm.positionType" />
          </el-form-item>
          <el-form-item label="职称">
            <el-input v-model="editForm.title" />
          </el-form-item>
          <el-form-item label="经验">
            <el-input v-model="editForm.experience" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="editForm.phone" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="editForm.status">
              <el-option label="待审核" value="PENDING" />
              <el-option label="已通过" value="APPROVED" />
              <el-option label="已驳回" value="REJECTED" />
              <el-option label="已冻结" value="FROZEN" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="驳回原因">
          <el-input v-model="editForm.rejectReason" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitEdit">保存修改</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailDrawerVisible" title="用户详情" size="420px">
      <template v-if="currentUser">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="姓名">{{ currentUser.fullName }}</el-descriptions-item>
          <el-descriptions-item label="账号">{{ currentUser.username }}</el-descriptions-item>
          <el-descriptions-item label="角色">{{ getRoleLabel(currentUser.role) }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ currentUser.email }}</el-descriptions-item>
          <el-descriptions-item label="机构">{{ currentUser.institution || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="岗位">{{ currentUser.positionType || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="职称">{{ currentUser.title || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="经验">{{ currentUser.experience || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ currentUser.phone || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ currentUser.status }}</el-descriptions-item>
          <el-descriptions-item label="驳回原因">{{ currentUser.rejectReason || '无' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatDate(currentUser.createdAt) }}</el-descriptions-item>
        </el-descriptions>

        <div class="drawer-section">
          <div class="drawer-title">学习课程与成绩</div>
          <el-table
            v-if="currentUserDetail?.learningCourses?.length"
            :data="currentUserDetail.learningCourses"
            size="small"
            style="width: 100%"
          >
            <el-table-column prop="courseName" label="课程" min-width="140" />
            <el-table-column prop="progress" label="进度" width="90" align="center">
              <template #default="{ row }">{{ row.progress }}%</template>
            </el-table-column>
            <el-table-column label="成绩" width="90" align="center">
              <template #default="{ row }">{{ row.examScore ?? '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" min-width="100" align="center">
              <template #default="{ row }">
                {{ row.examPassed ? '考试通过' : getStatusLabel(row.status) }}
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-else description="暂无学习记录" />
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.admin-container {
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 60px);
  background: #eef2f7;
}

.top-bar {
  padding: 24px 32px 18px;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
}

.toolbar-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.toolbar-row.secondary {
  margin-top: 16px;
}

.role-switch,
.filter-group {
  display: flex;
  align-items: center;
  gap: 22px;
}

.label {
  color: #111827;
  font-weight: 600;
}

.role-tab {
  cursor: pointer;
  color: #475569;
  transition: 0.2s ease;
}

.role-tab.active {
  color: #2563eb;
}

.summary-tip {
  color: #64748b;
  font-size: 14px;
}

.main-layout {
  flex: 1;
  display: grid;
  grid-template-columns: 240px 1fr;
}

.sidebar {
  padding: 24px;
  background: linear-gradient(180deg, #dbeafe, #eff6ff);
  border-right: 1px solid #dbeafe;
}

.sidebar-title {
  margin-bottom: 16px;
  font-size: 18px;
  color: #0f172a;
  font-weight: 600;
}

.menu-btn {
  width: 100%;
  justify-content: flex-start;
  margin-bottom: 12px;
}

.sidebar-note {
  margin-top: 18px;
}

.content-area {
  padding: 24px 28px 32px;
}

.list-title {
  margin-bottom: 16px;
  font-size: 20px;
  font-weight: 600;
  color: #111827;
}

.dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

:deep(.el-table) {
  border-radius: 18px;
  overflow: hidden;
}

:deep(.el-table th.el-table__cell) {
  background: #f8fafc !important;
}

.drawer-section {
  margin-top: 24px;
}

.drawer-title {
  margin-bottom: 12px;
  font-size: 16px;
  font-weight: 600;
  color: #111827;
}

@media (max-width: 1100px) {
  .main-layout {
    grid-template-columns: 1fr;
  }

  .dialog-grid {
    grid-template-columns: 1fr;
  }
}
</style>
