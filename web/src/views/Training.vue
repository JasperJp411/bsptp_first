<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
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
  previewVideoUrl?: string
  examScore?: number | null
  examPassed: boolean
  examAttempted: boolean
}

type ChapterItem = {
  id: number
  name: string
  description: string
  durationMinutes: number
  videoUrl: string
}

type CourseDetail = {
  id: number
  name: string
  description: string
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
  chapters: ChapterItem[]
}

const router = useRouter()
const courses = ref<CourseSummary[]>([])
const activeMenu = ref('PUBLIC')
const selectedCourseId = ref<number | null>(null)
const courseDetail = ref<CourseDetail | null>(null)
const selectedChapterId = ref<number | null>(null)
const selectedChapterProgress = ref(0)
const loading = ref(false)
const syncing = ref(false)
const studying = ref(false)

let studyTimer: number | null = null
let secondsSinceLastSync = 0

const selectedCourse = computed(() => courses.value.find((item) => item.id === selectedCourseId.value) ?? null)

const selectedChapterIndex = computed(() => {
  if (!courseDetail.value || !selectedChapterId.value) return 0
  return Math.max(0, courseDetail.value.chapters.findIndex((chapter) => chapter.id === selectedChapterId.value))
})

const selectedChapter = computed(() => {
  if (!courseDetail.value?.chapters.length) return null
  return (
    courseDetail.value.chapters.find((chapter) => chapter.id === selectedChapterId.value) ??
    courseDetail.value.chapters[0]
  )
})

function normalizeExternalVideoUrl(url: string) {
  if (!url) return ''
  const bilibiliMatch = url.match(/bilibili\.com\/video\/(BV[\w]+)/i)
  if (bilibiliMatch) {
    return `https://player.bilibili.com/player.html?bvid=${bilibiliMatch[1]}&page=1`
  }
  return url
}

const videoPlayer = computed(() => {
  const url = normalizeExternalVideoUrl(selectedChapter.value?.videoUrl || selectedCourse.value?.previewVideoUrl || '')
  if (!url) return { type: 'none', src: '' }

  if (url.includes('player.bilibili.com') || url.includes('youtube.com/embed')) {
    return { type: 'iframe', src: url }
  }
  return { type: 'video', src: url }
})

function progressRange(index: number, total: number) {
  const start = Math.round((index / total) * 100)
  const end = Math.round(((index + 1) / total) * 100)
  return { start, end }
}

function deriveChapterProgress(overallProgress: number, index: number, total: number) {
  const { start, end } = progressRange(index, total)
  if (overallProgress <= start) return 0
  if (overallProgress >= end) return 100
  return Math.round(((overallProgress - start) / Math.max(end - start, 1)) * 100)
}

function overallProgressFromChapter(index: number, chapterProgress: number, total: number) {
  return Math.min(100, Math.round(((index + chapterProgress / 100) / total) * 100))
}

function defaultChapterId(detail: CourseDetail) {
  const target = detail.chapters.find((_, index) => deriveChapterProgress(detail.progress, index, detail.chapters.length) < 100)
  return target?.id ?? detail.chapters[0]?.id ?? null
}

function syncCourseSummary(detail: CourseDetail) {
  courses.value = courses.value.map((course) =>
    course.id === detail.id
      ? {
          ...course,
          progress: detail.progress,
          status: detail.status,
          enrolled: detail.enrolled,
          examScore: detail.examScore,
          examPassed: detail.examPassed,
          examAttempted: detail.examAttempted,
        }
      : course,
  )
}

function stopStudy(sync = true) {
  studying.value = false
  secondsSinceLastSync = 0
  if (studyTimer) {
    window.clearInterval(studyTimer)
    studyTimer = null
  }
  if (sync) {
    void syncProgress(false)
  }
}

async function fetchCourses() {
  loading.value = true
  try {
    const { data } = await http.get<CourseSummary[]>('/courses', {
      params: { type: activeMenu.value },
    })
    courses.value = data
    if (!data.length) {
      selectedCourseId.value = null
      courseDetail.value = null
      selectedChapterId.value = null
      return
    }
    const nextId = data.some((course) => course.id === selectedCourseId.value) ? selectedCourseId.value! : data[0].id
    await selectCourse(nextId)
  } finally {
    loading.value = false
  }
}

async function selectCourse(courseId: number) {
  stopStudy(false)
  selectedCourseId.value = courseId
  const { data } = await http.get<CourseDetail>(`/courses/${courseId}`)
  courseDetail.value = data
  selectedChapterId.value = defaultChapterId(data)
  selectedChapterProgress.value = deriveChapterProgress(data.progress, selectedChapterIndex.value, data.chapters.length || 1)
  syncCourseSummary(data)
}

function handleMenuSelect(index: string) {
  activeMenu.value = index
  void fetchCourses()
}

function handleChapterSelect(chapterId: number) {
  stopStudy(false)
  selectedChapterId.value = chapterId
  if (courseDetail.value) {
    selectedChapterProgress.value = deriveChapterProgress(
      courseDetail.value.progress,
      selectedChapterIndex.value,
      courseDetail.value.chapters.length || 1,
    )
  }
}

async function ensureEnrollment() {
  if (!courseDetail.value || courseDetail.value.enrolled) return
  await http.post(`/courses/${courseDetail.value.id}/enroll`)
  ElMessage.success('已加入课程，开始记录学习进度')
  await selectCourse(courseDetail.value.id)
}

async function syncProgress(showMessage: boolean) {
  if (!courseDetail.value || !selectedChapter.value || syncing.value) return

  const total = Math.max(courseDetail.value.chapters.length, 1)
  const nextProgress = overallProgressFromChapter(selectedChapterIndex.value, selectedChapterProgress.value, total)
  if (nextProgress <= courseDetail.value.progress) return

  syncing.value = true
  try {
    const { data } = await http.put<CourseDetail>(`/courses/${courseDetail.value.id}/progress`, {
      progress: nextProgress,
    })
    courseDetail.value = data
    syncCourseSummary(data)
    selectedChapterProgress.value = Math.max(
      selectedChapterProgress.value,
      deriveChapterProgress(data.progress, selectedChapterIndex.value, total),
    )
    if (showMessage) {
      ElMessage.success(`学习进度已更新到 ${data.progress}%`)
    }
  } finally {
    syncing.value = false
  }
}

async function toggleStudy() {
  if (!courseDetail.value || !selectedChapter.value) {
    ElMessage.warning('当前课程暂无可学习视频')
    return
  }

  if (studying.value) {
    stopStudy(true)
    ElMessage.success('已暂停学习记录')
    return
  }

  await ensureEnrollment()
  studying.value = true
  secondsSinceLastSync = 0

  studyTimer = window.setInterval(() => {
    if (!selectedChapter.value || !courseDetail.value) return
    const seconds = Math.max(selectedChapter.value.durationMinutes * 60, 60)
    selectedChapterProgress.value = Math.min(100, selectedChapterProgress.value + 100 / seconds)
    secondsSinceLastSync += 1

    if (secondsSinceLastSync >= 5 || selectedChapterProgress.value >= 100) {
      secondsSinceLastSync = 0
      void syncProgress(false)
    }

    if (selectedChapterProgress.value >= 100) {
      stopStudy(true)
      ElMessage.success('当前章节学习完成')
    }
  }, 1000)
}

onMounted(() => {
  void fetchCourses()
})

onBeforeUnmount(() => stopStudy(true))
</script>

<template>
  <div class="training-container">
    <div class="sidebar">
      <el-menu
        :default-active="activeMenu"
        class="custom-menu"
        background-color="#374151"
        text-color="#fff"
        active-text-color="#fff"
        @select="handleMenuSelect"
      >
        <el-menu-item index="PUBLIC">公开课</el-menu-item>
        <el-menu-item index="REQUIRED">必修课</el-menu-item>
        <el-menu-item index="PLAN">计划流程性培训</el-menu-item>
      </el-menu>
    </div>

    <div class="main-content" v-loading="loading">
      <div class="course-grid" v-if="courses.length">
        <div
          v-for="course in courses"
          :key="course.id"
          class="course-card"
          :class="{ active: course.id === selectedCourseId }"
          @click="selectCourse(course.id)"
        >
          <div class="img-wrapper">
            <img
              :src="course.coverImage || 'https://images.unsplash.com/photo-1584515933487-779824d29309?auto=format&fit=crop&w=600&q=80'"
              :alt="course.name"
            />
          </div>
          <div class="info">
            <h3 class="title">{{ course.name }}</h3>
            <p class="meta">{{ course.durationHours }} 学时 · {{ course.teacherName }}</p>
            <div class="card-tags">
              <el-tag size="small">{{ course.progress }}%</el-tag>
              <el-tag size="small" :type="course.examPassed ? 'success' : course.examAttempted ? 'warning' : 'info'">
                {{ course.examPassed ? `成绩 ${course.examScore ?? 0}` : course.examAttempted ? `待通过 ${course.examScore ?? 0}` : '未考试' }}
              </el-tag>
            </div>
          </div>
        </div>
      </div>

      <div v-if="courseDetail" class="preview-panel">
        <div class="player-card">
          <div class="panel-head">
            <div>
              <h2>{{ courseDetail.name }}</h2>
              <p>{{ courseDetail.description || '请选择课程并开始学习。' }}</p>
            </div>
            <div class="head-tags">
              <el-tag>{{ courseDetail.type }}</el-tag>
              <el-tag type="success">{{ courseDetail.category }}</el-tag>
            </div>
          </div>

          <div class="player-box">
            <iframe
              v-if="videoPlayer.type === 'iframe'"
              :src="videoPlayer.src"
              allowfullscreen
              frameborder="0"
            />
            <video v-else-if="videoPlayer.type === 'video'" :src="videoPlayer.src" controls />
            <div v-else class="empty-player">当前章节暂无视频链接</div>
          </div>

          <div class="progress-area">
            <div class="progress-line">
              <span>课程进度</span>
              <strong>{{ courseDetail.progress }}%</strong>
            </div>
            <el-progress :percentage="courseDetail.progress" :stroke-width="12" />
            <div class="progress-line sub">
              <span>当前章节</span>
              <strong>{{ Math.round(selectedChapterProgress) }}%</strong>
            </div>
            <el-progress :percentage="Math.round(selectedChapterProgress)" :stroke-width="10" />
          </div>

          <div class="action-row">
            <el-button type="primary" :loading="syncing" @click="toggleStudy">
              {{ studying ? '暂停记录学习' : '开始记录学习' }}
            </el-button>
            <el-button plain @click="syncProgress(true)">手动同步进度</el-button>
            <el-button plain @click="router.push(`/course/${courseDetail.id}`)">进入课程详情</el-button>
            <el-button
              :type="courseDetail.examPassed ? 'success' : 'warning'"
              :disabled="!courseDetail.examId || courseDetail.progress < 100 || courseDetail.examPassed"
              @click="router.push(`/exam/${courseDetail.examId}`)"
            >
              {{ courseDetail.examPassed ? `考试已通过 ${courseDetail.examScore ?? 0}分` : '进入考试' }}
            </el-button>
          </div>

          <el-alert
            type="info"
            :closable="false"
            title="当前页面支持播放外部视频链接，并在学习停留期间自动同步课程进度。若后续接入 Bilibili 播放器链接，也可直接嵌入播放。"
          />
        </div>

        <div class="chapter-card">
          <div class="panel-title">章节学习</div>
          <div v-if="courseDetail.chapters.length" class="chapter-list">
            <button
              v-for="(chapter, index) in courseDetail.chapters"
              :key="chapter.id"
              type="button"
              class="chapter-item"
              :class="{ active: chapter.id === selectedChapterId }"
              @click="handleChapterSelect(chapter.id)"
            >
              <div>
                <strong>第{{ index + 1 }}章 {{ chapter.name }}</strong>
                <p>{{ chapter.description || '暂无章节说明' }}</p>
              </div>
              <span>{{ chapter.durationMinutes }} 分钟</span>
            </button>
          </div>
          <el-empty v-else description="暂无章节内容" />
        </div>
      </div>

      <div v-if="courses.length === 0" class="empty-state">
        <el-empty description="暂无课程数据" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.training-container {
  display: flex;
  min-height: calc(100vh - 60px);
}

.sidebar {
  width: 240px;
  background-color: #374151;
}

.custom-menu {
  border-right: none;
}

.custom-menu .el-menu-item {
  font-size: 18px;
  text-align: center;
  justify-content: center;
  border-bottom: 1px solid #4b5563;
}

.custom-menu .el-menu-item.is-active {
  background-color: #2563eb !important;
}

.main-content {
  flex: 1;
  padding: 32px 40px;
  overflow-y: auto;
  background: #f8fafc;
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 24px;
  margin-bottom: 28px;
}

.course-card,
.player-card,
.chapter-card {
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 14px 40px rgba(15, 23, 42, 0.08);
}

.course-card {
  cursor: pointer;
  transition: 0.2s ease;
  overflow: hidden;
  border: 2px solid transparent;
}

.course-card.active {
  border-color: #3b82f6;
}

.course-card:hover {
  transform: translateY(-3px);
}

.img-wrapper {
  width: 100%;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: #f3f4f6;
}

.img-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info {
  padding: 16px 18px 18px;
}

.title {
  margin: 0 0 8px;
  color: #111827;
}

.meta {
  margin: 0 0 12px;
  color: #64748b;
}

.card-tags,
.head-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.preview-panel {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(320px, 0.8fr);
  gap: 24px;
}

.player-card,
.chapter-card {
  padding: 24px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.panel-head h2 {
  margin: 0 0 8px;
}

.panel-head p {
  margin: 0;
  color: #64748b;
}

.player-box {
  width: 100%;
  aspect-ratio: 16 / 9;
  background: #0f172a;
  border-radius: 18px;
  overflow: hidden;
  margin-bottom: 20px;
}

.player-box iframe,
.player-box video {
  width: 100%;
  height: 100%;
  display: block;
  border: 0;
}

.empty-player {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #cbd5e1;
}

.progress-area {
  padding: 18px 20px;
  background: #f8fafc;
  border-radius: 16px;
  margin-bottom: 18px;
}

.progress-line {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
  color: #0f172a;
}

.progress-line.sub {
  margin-top: 14px;
}

.action-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.panel-title {
  margin-bottom: 16px;
  font-size: 20px;
  font-weight: 600;
}

.chapter-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.chapter-item {
  width: 100%;
  border: 1px solid #dbeafe;
  border-radius: 16px;
  background: #f8fbff;
  padding: 16px 18px;
  display: flex;
  justify-content: space-between;
  gap: 16px;
  text-align: left;
  cursor: pointer;
}

.chapter-item.active {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.12);
}

.chapter-item strong {
  display: block;
  margin-bottom: 6px;
  color: #1f2937;
}

.chapter-item p {
  margin: 0;
  color: #64748b;
  line-height: 1.6;
}

.empty-state {
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
}

@media (max-width: 1100px) {
  .preview-panel {
    grid-template-columns: 1fr;
  }
}
</style>
