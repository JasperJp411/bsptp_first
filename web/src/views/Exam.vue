<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '../store/user'

type Question = {
  id: number
  type: string
  title: string
  options: string[]
  score: number
}

type ExamDetail = {
  id: number
  courseId: number
  name: string
  description: string
  durationMinutes: number
  totalScore: number
  passScore: number
  questions: Question[]
}

type ExamOverviewItem = {
  examId: number
  courseId: number
  courseName: string
  examName: string
  progress: number
  passScore: number
  examScore?: number | null
  examPassed: boolean
  examAttempted: boolean
  available: boolean
}

type ExamOverviewResponse = {
  pendingExams: ExamOverviewItem[]
  completedExams: ExamOverviewItem[]
}

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const exam = ref<ExamDetail | null>(null)
const overview = ref<ExamOverviewResponse>({ pendingExams: [], completedExams: [] })
const answers = ref<Record<number, string>>({})
const currentIndex = ref(0)
const timeLeft = ref(0)
let timer: number | null = null

const isHubMode = computed(() => route.params.id === '0')

const currentQuestion = computed(() => {
  if (!exam.value || exam.value.questions.length === 0) return null
  return exam.value.questions[currentIndex.value]
})

const formattedTime = computed(() => {
  const minutes = Math.floor(timeLeft.value / 60).toString().padStart(2, '0')
  const seconds = (timeLeft.value % 60).toString().padStart(2, '0')
  return `${minutes}:${seconds}`
})

const answeredCount = computed(() => {
  if (!exam.value) return 0
  return exam.value.questions.filter((question) => Boolean(answers.value[question.id]?.trim())).length
})

function resetTimer() {
  if (timer) {
    window.clearInterval(timer)
    timer = null
  }
}

function getQuestionTypeLabel(type: string) {
  if (type === 'fill_in') return '填空题'
  if (type === 'single') return '单选题'
  return '试题'
}

async function fetchOverview() {
  loading.value = true
  try {
    const { data } = await http.get<ExamOverviewResponse>('/exams/overview')
    overview.value = data
  } finally {
    loading.value = false
  }
}

async function fetchExam() {
  loading.value = true
  resetTimer()
  exam.value = null
  answers.value = {}
  currentIndex.value = 0

  try {
    const { data } = await http.get<ExamDetail>(`/exams/${route.params.id}`)
    exam.value = data
    timeLeft.value = data.durationMinutes * 60
    timer = window.setInterval(() => {
      if (timeLeft.value > 0) {
        timeLeft.value -= 1
      } else {
        resetTimer()
        submitExam(true)
      }
    }, 1000)
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '加载考试失败')
    router.push('/exam/0')
  } finally {
    loading.value = false
  }
}

async function loadPage() {
  if (isHubMode.value) {
    resetTimer()
    await fetchOverview()
    return
  }
  await fetchExam()
}

function goToQuestion(index: number) {
  currentIndex.value = index
}

function nextQuestion() {
  if (exam.value && currentIndex.value < exam.value.questions.length - 1) {
    currentIndex.value += 1
  }
}

function prevQuestion() {
  if (currentIndex.value > 0) {
    currentIndex.value -= 1
  }
}

function goToExam(item: ExamOverviewItem) {
  if (!item.available) {
    ElMessage.warning(item.progress < 100 ? '请先完成课程学习进度后再参加考试' : '当前考试暂不可进入')
    return
  }
  router.push(`/exam/${item.examId}`)
}

async function submitExam(auto = false) {
  if (!exam.value) return

  if (!auto) {
    try {
      await ElMessageBox.confirm('确定要提交本次试卷吗？', '提交确认', { type: 'warning' })
    } catch {
      return
    }
  }

  resetTimer()

  const payload = {
    answers: exam.value.questions.map((question) => ({
      questionId: question.id,
      answer: answers.value[question.id] || '',
    })),
  }

  try {
    const { data } = await http.post<{ score: number; passed: boolean; message: string }>(
      `/exams/${exam.value.id}/submit`,
      payload,
    )
    await ElMessageBox.alert(
      `${data.passed ? '考试通过' : '考试未通过'}，本次成绩 ${data.score} 分。`,
      '考试结束',
      { confirmButtonText: '返回考试测评' },
    )
    router.push('/exam/0')
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '提交失败')
  }
}

watch(() => route.params.id, loadPage)

onMounted(loadPage)
onBeforeUnmount(resetTimer)
</script>

<template>
  <div v-if="isHubMode" v-loading="loading" class="exam-hub">
    <div class="hub-header">
      <div>
        <h2>考试测评</h2>
        <p>查看未考和已通过考试，满足学习进度后可直接进入答题。</p>
      </div>
      <div class="hub-stats">
        <el-statistic title="待参加" :value="overview.pendingExams.length" />
        <el-statistic title="已通过" :value="overview.completedExams.length" />
      </div>
    </div>

    <section class="hub-section">
      <div class="section-title">未完成考试</div>
      <div v-if="overview.pendingExams.length" class="exam-grid">
        <article v-for="item in overview.pendingExams" :key="item.examId" class="exam-card">
          <div class="card-top">
            <div>
              <h3>{{ item.courseName }}</h3>
              <p>{{ item.examName }}</p>
            </div>
            <el-tag :type="item.available ? 'warning' : 'info'">
              {{ item.examAttempted ? '已考未通过' : item.available ? '可参加' : item.progress < 100 ? '待完成学习' : '待开放' }}
            </el-tag>
          </div>
          <div class="card-meta">
            <span>课程进度 {{ item.progress }}%</span>
            <span>及格线 {{ item.passScore }} 分</span>
            <span v-if="item.examAttempted">当前成绩 {{ item.examScore ?? 0 }} 分</span>
            <span v-else>当前成绩 暂无</span>
          </div>
          <div class="card-actions">
            <el-button type="primary" :disabled="!item.available" @click="goToExam(item)">进入答题</el-button>
            <el-button plain @click="router.push(`/course/${item.courseId}`)">查看课程</el-button>
          </div>
        </article>
      </div>
      <el-empty v-else description="当前没有待参加的考试" />
    </section>

    <section class="hub-section">
      <div class="section-title">已通过考试</div>
      <el-table v-if="overview.completedExams.length" :data="overview.completedExams" style="width: 100%">
        <el-table-column prop="courseName" label="课程" min-width="220" />
        <el-table-column prop="examName" label="考试" min-width="220" />
        <el-table-column prop="examScore" label="成绩" width="120" align="center">
          <template #default="{ row }">{{ row.examScore ?? '-' }} 分</template>
        </el-table-column>
        <el-table-column prop="passScore" label="及格线" width="120" align="center">
          <template #default="{ row }">{{ row.passScore }} 分</template>
        </el-table-column>
        <el-table-column label="状态" width="140" align="center">
          <template #default>
            <el-tag type="success">已通过</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/course/${row.courseId}`)">查看课程</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无已通过考试记录" />
    </section>
  </div>

  <div v-else v-loading="loading" class="paper-page">
    <div v-if="exam" class="paper-layout">
      <section class="paper-main">
        <div class="paper-head">
          <div>
            <h2>{{ exam.name }}</h2>
            <p>{{ exam.description || '请在规定时间内完成本次考试。' }}</p>
          </div>
          <div class="paper-badges">
            <el-tag effect="plain">总分 {{ exam.totalScore }}</el-tag>
            <el-tag type="success" effect="plain">及格 {{ exam.passScore }}</el-tag>
          </div>
        </div>

        <div v-if="currentQuestion" class="question-card">
          <div class="question-title">
            {{ currentIndex + 1 }} / {{ exam.questions.length }} {{ getQuestionTypeLabel(currentQuestion.type) }}
          </div>
          <h3>{{ currentQuestion.title }}</h3>
          <p class="question-score">本题 {{ currentQuestion.score }} 分</p>

          <el-radio-group
            v-if="currentQuestion.options?.length"
            v-model="answers[currentQuestion.id]"
            class="options-group"
          >
            <el-radio v-for="option in currentQuestion.options" :key="option" :label="option" size="large">
              {{ option }}
            </el-radio>
          </el-radio-group>

          <el-input
            v-else
            v-model="answers[currentQuestion.id]"
            type="textarea"
            :rows="5"
            placeholder="请输入答案"
          />

          <div class="question-actions">
            <el-button :disabled="currentIndex === 0" @click="prevQuestion">上一题</el-button>
            <el-button
              v-if="currentIndex < exam.questions.length - 1"
              type="primary"
              @click="nextQuestion"
            >
              下一题
            </el-button>
            <el-button v-else type="success" @click="submitExam(false)">提交试卷</el-button>
          </div>
        </div>
      </section>

      <aside class="paper-side">
        <div class="timer-card">
          <div class="timer-label">剩余时间</div>
          <div class="timer-value" :class="{ danger: timeLeft < 300 }">{{ formattedTime }}</div>
          <div class="timer-tip">已作答 {{ answeredCount }} / {{ exam.questions.length }}</div>
        </div>

        <div class="question-nav">
          <button
            v-for="(question, index) in exam.questions"
            :key="question.id"
            type="button"
            class="nav-item"
            :class="{ active: index === currentIndex, answered: Boolean(answers[question.id]) }"
            @click="goToQuestion(index)"
          >
            {{ index + 1 }}
          </button>
        </div>

        <el-button class="submit-btn" type="primary" @click="submitExam(false)">提交成绩</el-button>
        <el-button plain @click="router.push('/exam/0')">返回列表</el-button>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.exam-hub,
.paper-page {
  max-width: 1280px;
  margin: 0 auto;
  padding: 32px 24px 48px;
}

.hub-header,
.hub-section,
.question-card,
.paper-side,
.paper-head {
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 14px 40px rgba(15, 23, 42, 0.08);
}

.hub-header {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 28px;
  margin-bottom: 24px;
}

.hub-header h2,
.paper-head h2 {
  margin: 0 0 8px;
  color: #111827;
}

.hub-header p,
.paper-head p {
  margin: 0;
  color: #64748b;
}

.hub-stats {
  display: flex;
  gap: 32px;
  align-items: center;
}

.hub-section {
  padding: 24px;
  margin-bottom: 24px;
}

.section-title {
  margin-bottom: 18px;
  font-size: 20px;
  font-weight: 600;
  color: #111827;
}

.exam-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 18px;
}

.exam-card {
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  padding: 20px;
  background: #f8fafc;
}

.card-top,
.card-actions {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.card-top h3 {
  margin: 0 0 6px;
  color: #111827;
}

.card-top p {
  margin: 0;
  color: #64748b;
}

.card-meta {
  display: grid;
  gap: 8px;
  margin: 16px 0 20px;
  color: #475569;
}

.paper-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 24px;
}

.paper-main {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.paper-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 24px;
}

.paper-badges {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.question-card {
  padding: 28px;
}

.question-title {
  margin-bottom: 12px;
  color: #2563eb;
  font-weight: 600;
}

.question-card h3 {
  margin: 0 0 10px;
  color: #111827;
  line-height: 1.6;
}

.question-score {
  margin: 0 0 20px;
  color: #64748b;
}

.options-group {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.question-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
}

.paper-side {
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 18px;
  height: fit-content;
}

.timer-card {
  padding: 20px;
  border-radius: 18px;
  background: #eff6ff;
  text-align: center;
}

.timer-label {
  color: #334155;
  margin-bottom: 8px;
}

.timer-value {
  font-size: 40px;
  font-weight: 700;
  color: #0f172a;
  font-family: monospace;
}

.timer-value.danger {
  color: #dc2626;
}

.timer-tip {
  margin-top: 8px;
  color: #64748b;
}

.question-nav {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
}

.nav-item {
  border: none;
  border-radius: 12px;
  background: #e2e8f0;
  color: #0f172a;
  height: 42px;
  cursor: pointer;
}

.nav-item.active {
  background: #2563eb;
  color: #fff;
}

.nav-item.answered {
  box-shadow: inset 0 0 0 2px #22c55e;
}

.submit-btn {
  width: 100%;
}

@media (max-width: 1024px) {
  .hub-header,
  .paper-head,
  .paper-layout {
    grid-template-columns: 1fr;
    display: grid;
  }

  .hub-stats {
    justify-content: flex-start;
  }
}
</style>
