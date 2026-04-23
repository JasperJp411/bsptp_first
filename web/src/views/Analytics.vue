<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { http } from '../store/user'

type AnalyticsOverview = {
  totalUsers: number
  activeLearners: number
  totalCourses: number
  totalExams: number
  totalEnrollments: number
  averageProgress: number
  examPassRate: number
  averageExamScore: number
}

type AnalyticsCourseItem = {
  courseId: number
  courseName: string
  category: string
  teacherName: string
  enrollmentCount: number
  averageProgress: number
  completedCount: number
  completionRate: number
  averageScore?: number | null
}

type AnalyticsExamItem = {
  examId: number
  examName: string
  courseName: string
  attemptCount: number
  passCount: number
  passRate: number
  averageScore?: number | null
  highestScore?: number | null
}

type AnalyticsInstitutionItem = {
  institution: string
  learnerCount: number
  averageProgress: number
  passedExamCount: number
}

type AnalyticsLearnerItem = {
  userId: number
  fullName: string
  institution: string
  enrolledCourses: number
  completedCourses: number
  averageProgress: number
  bestExamScore?: number | null
}

type AnalyticsResponse = {
  overview: AnalyticsOverview
  courseStats: AnalyticsCourseItem[]
  examStats: AnalyticsExamItem[]
  institutionStats: AnalyticsInstitutionItem[]
  learnerRanking: AnalyticsLearnerItem[]
}

const loading = ref(false)
const analytics = ref<AnalyticsResponse | null>(null)

const overviewCards = computed(() => {
  if (!analytics.value) return []
  const overview = analytics.value.overview
  return [
    { label: '学员总数', value: overview.totalUsers, tone: 'blue' },
    { label: '活跃学员', value: overview.activeLearners, tone: 'green' },
    { label: '课程总数', value: overview.totalCourses, tone: 'cyan' },
    { label: '考试总数', value: overview.totalExams, tone: 'orange' },
    { label: '选课记录', value: overview.totalEnrollments, tone: 'purple' },
    { label: '平均进度', value: `${overview.averageProgress}%`, tone: 'blue' },
    { label: '考试通过率', value: `${overview.examPassRate}%`, tone: 'green' },
    { label: '平均成绩', value: `${overview.averageExamScore} 分`, tone: 'orange' },
  ]
})

function scoreText(value?: number | null) {
  return value == null ? '-' : `${value} 分`
}

async function fetchAnalytics() {
  loading.value = true
  try {
    const { data } = await http.get<AnalyticsResponse>('/admin/analytics')
    analytics.value = data
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void fetchAnalytics()
})
</script>

<template>
  <div class="analytics-page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>统计分析</h2>
        <p>查看平台学习运营数据，包括课程完成情况、考试通过率、机构分布和学员排行。</p>
      </div>
      <el-button @click="fetchAnalytics">刷新统计</el-button>
    </div>

    <div class="overview-grid">
      <div v-for="card in overviewCards" :key="card.label" class="overview-card" :class="card.tone">
        <span>{{ card.label }}</span>
        <strong>{{ card.value }}</strong>
      </div>
    </div>

    <div class="panel-grid">
      <section class="panel full">
        <div class="panel-title">课程统计</div>
        <el-table :data="analytics?.courseStats || []" style="width: 100%">
          <el-table-column prop="courseName" label="课程" min-width="180" />
          <el-table-column prop="category" label="分类" min-width="120" />
          <el-table-column prop="teacherName" label="讲师" min-width="120" />
          <el-table-column prop="enrollmentCount" label="选课人数" width="100" align="center" />
          <el-table-column prop="averageProgress" label="平均进度" width="110" align="center">
            <template #default="{ row }">{{ row.averageProgress }}%</template>
          </el-table-column>
          <el-table-column prop="completedCount" label="完成人数" width="100" align="center" />
          <el-table-column prop="completionRate" label="完成率" width="100" align="center">
            <template #default="{ row }">{{ row.completionRate }}%</template>
          </el-table-column>
          <el-table-column label="平均成绩" width="110" align="center">
            <template #default="{ row }">{{ scoreText(row.averageScore) }}</template>
          </el-table-column>
        </el-table>
      </section>

      <section class="panel">
        <div class="panel-title">考试统计</div>
        <el-table :data="analytics?.examStats || []" size="small" style="width: 100%">
          <el-table-column prop="examName" label="考试" min-width="160" />
          <el-table-column prop="courseName" label="课程" min-width="160" />
          <el-table-column prop="attemptCount" label="作答" width="72" align="center" />
          <el-table-column prop="passCount" label="通过" width="72" align="center" />
          <el-table-column prop="passRate" label="通过率" width="90" align="center">
            <template #default="{ row }">{{ row.passRate }}%</template>
          </el-table-column>
          <el-table-column label="均分" width="90" align="center">
            <template #default="{ row }">{{ scoreText(row.averageScore) }}</template>
          </el-table-column>
          <el-table-column label="最高分" width="90" align="center">
            <template #default="{ row }">{{ scoreText(row.highestScore) }}</template>
          </el-table-column>
        </el-table>
      </section>

      <section class="panel">
        <div class="panel-title">机构分布</div>
        <el-table :data="analytics?.institutionStats || []" size="small" style="width: 100%">
          <el-table-column prop="institution" label="机构" min-width="220" />
          <el-table-column prop="learnerCount" label="学员数" width="90" align="center" />
          <el-table-column prop="averageProgress" label="平均进度" width="100" align="center">
            <template #default="{ row }">{{ row.averageProgress }}%</template>
          </el-table-column>
          <el-table-column prop="passedExamCount" label="通过次数" width="100" align="center" />
        </el-table>
      </section>

      <section class="panel full">
        <div class="panel-title">学员学习排行</div>
        <el-table :data="analytics?.learnerRanking || []" style="width: 100%">
          <el-table-column type="index" label="排名" width="70" align="center" />
          <el-table-column prop="fullName" label="姓名" min-width="120" />
          <el-table-column prop="institution" label="机构" min-width="200" />
          <el-table-column prop="enrolledCourses" label="选课数" width="90" align="center" />
          <el-table-column prop="completedCourses" label="完成数" width="90" align="center" />
          <el-table-column prop="averageProgress" label="平均进度" width="110" align="center">
            <template #default="{ row }">{{ row.averageProgress }}%</template>
          </el-table-column>
          <el-table-column label="最佳成绩" width="110" align="center">
            <template #default="{ row }">{{ scoreText(row.bestExamScore) }}</template>
          </el-table-column>
        </el-table>
      </section>
    </div>
  </div>
</template>

<style scoped>
.analytics-page {
  max-width: 1360px;
  margin: 0 auto;
  padding: 28px 32px 40px;
}

.page-head,
.panel,
.overview-card {
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 14px 40px rgba(15, 23, 42, 0.08);
}

.page-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 24px 28px;
  margin-bottom: 24px;
}

.page-head h2 {
  margin: 0 0 8px;
  color: #111827;
}

.page-head p {
  margin: 0;
  color: #64748b;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  margin-bottom: 24px;
}

.overview-card {
  padding: 20px 22px;
}

.overview-card span {
  display: block;
  color: #64748b;
  margin-bottom: 12px;
}

.overview-card strong {
  font-size: 28px;
  color: #111827;
}

.overview-card.blue {
  border-top: 4px solid #3b82f6;
}

.overview-card.green {
  border-top: 4px solid #10b981;
}

.overview-card.orange {
  border-top: 4px solid #f59e0b;
}

.overview-card.cyan {
  border-top: 4px solid #06b6d4;
}

.overview-card.purple {
  border-top: 4px solid #8b5cf6;
}

.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
}

.panel.full {
  grid-column: 1 / -1;
}

.panel {
  padding: 24px;
}

.panel-title {
  margin-bottom: 18px;
  font-size: 20px;
  font-weight: 600;
  color: #111827;
}

@media (max-width: 1100px) {
  .overview-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .panel-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 680px) {
  .overview-grid {
    grid-template-columns: 1fr;
  }

  .page-head {
    display: block;
  }
}
</style>
