<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { http } from '../store/user'

type CourseSummary = {
  id: number
  name: string
  type: string
  category: string
  durationHours: number
  teacherName: string
  coverImage: string
  progress: number
  status: string
  enrolled: boolean
  examId?: number | null
  examScore?: number | null
  examPassed: boolean
  examAttempted: boolean
}

type HomeStats = {
  totalHours: number
  finishedHours: number
  pendingHours: number
  pendingReviews: number
}

const router = useRouter()
const stats = ref<HomeStats | null>(null)
const courses = ref<CourseSummary[]>([])

async function fetchProfileData() {
  const [{ data: summary }, { data: courseList }] = await Promise.all([
    http.get<HomeStats>('/profile/summary'),
    http.get<CourseSummary[]>('/courses')
  ])
  stats.value = summary
  courses.value = courseList
}

function getTypeLabel(type: string) {
  const map: Record<string, string> = {
    'PUBLIC': '公开课',
    'REQUIRED': '必修课',
    'PLAN': '计划流程性培训'
  }
  return map[type] || type
}

function getStatusLabel(status: string) {
  const map: Record<string, string> = {
    'Completed': '已完成',
    'Pending Exam': '待考试',
    'Exam Not Passed': '考试未通过',
    'Learning': '学习中',
    'Not Started': '未开始',
    'Not Enrolled': '未报名'
  }
  return map[status] || status
}

function handleAction(row: CourseSummary) {
  router.push(`/course/${row.id}`)
}

onMounted(() => {
  fetchProfileData()
})
</script>

<template>
  <div class="profile-container">
    <h2 class="page-title">个人中心</h2>
    
    <div class="stats-row" v-if="stats">
      <div class="stat-card">
        <div class="stat-label">总培训学时</div>
        <div class="stat-value">{{ stats.totalHours }} 学时</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">已完成学时</div>
        <div class="stat-value">{{ stats.finishedHours }} 学时</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">未完成学时</div>
        <div class="stat-value">{{ stats.pendingHours }} 学时</div>
      </div>
    </div>
    
    <div class="course-table-container">
      <el-table :data="courses" style="width: 100%" :header-cell-style="{ background: '#f9fafb', color: '#1f2937', fontWeight: 'normal', fontSize: '16px' }">
        <el-table-column prop="name" label="课程名称" min-width="200" align="center" />
        <el-table-column prop="type" label="培训类型" width="180" align="center">
          <template #default="{ row }">
            {{ getTypeLabel(row.type) }}
          </template>
        </el-table-column>
        <el-table-column prop="progress" label="学习进度" width="150" align="center">
          <template #default="{ row }">
            {{ row.progress }}%
          </template>
        </el-table-column>
        <el-table-column label="考试成绩" width="150" align="center">
          <template #default="{ row }">
            <span v-if="row.examAttempted">{{ row.examScore ?? 0 }} 分</span>
            <span v-else>未考试</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="150" align="center">
          <template #default="{ row }">
            {{ row.examPassed ? '考试通过' : getStatusLabel(row.status) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleAction(row)">
              {{ row.progress === 100 ? '查看' : (row.progress > 0 ? '继续' : '开始') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <div class="table-footer">
        <div class="summary-text">
          共 {{ courses.length }} 门课程（已完成 {{ courses.filter(c => c.progress === 100).length }} 门、学习中 {{ courses.filter(c => c.progress > 0 && c.progress < 100).length }} 门、未开始 {{ courses.filter(c => c.progress === 0).length }} 门）
        </div>
        <el-pagination layout="prev, pager, next" :total="courses.length" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-container {
  max-width: 1000px;
  margin: 0 auto;
  padding: 40px 20px;
}

.page-title {
  font-size: 28px;
  font-weight: 500;
  color: #111827;
  margin-bottom: 40px;
}

.stats-row {
  display: flex;
  gap: 40px;
  margin-bottom: 60px;
}

.stat-card {
  flex: 1;
  background-color: #f3f4f6;
  padding: 30px;
  text-align: center;
  border-radius: 8px;
}

.stat-label {
  font-size: 18px;
  color: #1f2937;
  margin-bottom: 20px;
}

.stat-value {
  font-size: 24px;
  color: #111827;
}

.course-table-container {
  border: 1px solid #e5e7eb;
  border-radius: 4px;
  overflow: hidden;
}

:deep(.el-table__row) {
  font-size: 16px;
  height: 60px;
}

.table-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-top: 1px solid #e5e7eb;
  background-color: #fff;
}

.summary-text {
  font-size: 15px;
  color: #374151;
}
</style>
