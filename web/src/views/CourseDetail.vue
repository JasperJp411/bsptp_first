<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '../store/user'

type ChapterItem = {
  id: number
  name: string
  description: string
  durationMinutes: number
  videoUrl: string
}

type NoteItem = {
  id: number
  courseId: number
  content: string
  createdAt: string
}

type CommentItem = {
  id: number
  author: string
  rating: number
  content: string
  anonymous: boolean
  createdAt: string
}

type MaterialItem = {
  attachmentId: number
  chapterId: number
  chapterName: string
  fileName: string
  fileType: string
  fileSize: number
  downloadUrl: string
  createdAt: string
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
  materials: MaterialItem[]
  notes: NoteItem[]
  comments: CommentItem[]
}

const route = useRoute()
const router = useRouter()
const course = ref<CourseDetail | null>(null)
const selectedChapterId = ref<number | null>(null)
const selectedChapterProgress = ref(0)
const studying = ref(false)
const syncing = ref(false)
const savingNote = ref(false)
const savingComment = ref(false)
const noteForm = ref({ content: '' })
const commentForm = ref({ rating: 5, content: '', anonymous: false })

let studyTimer: number | null = null
let secondsSinceLastSync = 0

const selectedChapter = computed(() => {
  if (!course.value?.chapters.length) return null
  return course.value.chapters.find((item) => item.id === selectedChapterId.value) ?? course.value.chapters[0]
})

const selectedChapterIndex = computed(() => {
  if (!course.value || !selectedChapterId.value) return 0
  return Math.max(0, course.value.chapters.findIndex((chapter) => chapter.id === selectedChapterId.value))
})

const studyButtonText = computed(() => {
  if (!course.value) return '开始学习'
  if (!course.value.enrolled) return '加入课程并开始学习'
  return studying.value ? '暂停记录学习' : `开始学习${selectedChapter.value ? `《${selectedChapter.value.name}》` : ''}`
})

const examButtonText = computed(() => {
  if (!course.value?.examId) return '该课程暂无考试'
  if (course.value.examPassed) return `考试已通过 ${course.value.examScore ?? 0} 分`
  if (course.value.progress < 100) return '完成全部章节后可考试'
  return '进入考试'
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
  const url = normalizeExternalVideoUrl(selectedChapter.value?.videoUrl || '')
  if (!url) return { type: 'none', src: '' }
  if (url.includes('player.bilibili.com') || url.includes('youtube.com/embed')) {
    return { type: 'iframe', src: url }
  }
  return { type: 'video', src: url }
})

function formatDate(value: string) {
  return new Date(value).toLocaleString()
}

function formatFileSize(size: number) {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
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
  const nextChapter = detail.chapters.find(
    (_, index) => deriveChapterProgress(detail.progress, index, detail.chapters.length) < 100,
  )
  return nextChapter?.id ?? detail.chapters[0]?.id ?? null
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

async function fetchCourseDetail() {
  const { data } = await http.get<CourseDetail>(`/courses/${route.params.id}`)
  course.value = data
  selectedChapterId.value = defaultChapterId(data)
  selectedChapterProgress.value = deriveChapterProgress(data.progress, selectedChapterIndex.value, data.chapters.length || 1)
}

async function ensureEnrollment() {
  if (!course.value || course.value.enrolled) return
  await http.post(`/courses/${course.value.id}/enroll`)
  ElMessage.success('已加入课程，可以开始学习')
  await fetchCourseDetail()
}

async function syncProgress(showMessage: boolean) {
  if (!course.value || !selectedChapter.value || syncing.value) return

  const total = Math.max(course.value.chapters.length, 1)
  const nextProgress = overallProgressFromChapter(selectedChapterIndex.value, selectedChapterProgress.value, total)
  if (nextProgress <= course.value.progress) return

  syncing.value = true
  try {
    const { data } = await http.put<CourseDetail>(`/courses/${course.value.id}/progress`, {
      progress: nextProgress,
    })
    course.value = data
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

async function handleEnrollOrStudy() {
  if (!course.value || !selectedChapter.value) {
    ElMessage.warning('当前课程暂无章节内容')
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
    if (!selectedChapter.value || !course.value) return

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

function handleChapterSelect(chapterId: number) {
  stopStudy(false)
  selectedChapterId.value = chapterId
  if (course.value) {
    selectedChapterProgress.value = deriveChapterProgress(
      course.value.progress,
      selectedChapterIndex.value,
      course.value.chapters.length || 1,
    )
  }
}

async function submitNote() {
  if (!course.value || !noteForm.value.content.trim()) return
  savingNote.value = true
  try {
    const { data } = await http.post<NoteItem[]>(`/courses/${course.value.id}/notes`, {
      content: noteForm.value.content.trim(),
    })
    course.value = { ...course.value, notes: data }
    noteForm.value.content = ''
    ElMessage.success('笔记已保存')
  } finally {
    savingNote.value = false
  }
}

async function submitComment() {
  if (!course.value || !commentForm.value.content.trim()) return
  savingComment.value = true
  try {
    const { data } = await http.post<CommentItem[]>(`/courses/${course.value.id}/comments`, {
      rating: commentForm.value.rating,
      content: commentForm.value.content.trim(),
      anonymous: commentForm.value.anonymous,
    })
    course.value = { ...course.value, comments: data }
    commentForm.value = { rating: 5, content: '', anonymous: false }
    ElMessage.success('评论已发布')
  } finally {
    savingComment.value = false
  }
}

function handleExam() {
  if (!course.value?.examId) {
    ElMessage.warning('该课程暂无考试')
    return
  }
  if (course.value.examPassed) {
    ElMessage.success(`该课程考试已通过，当前成绩 ${course.value.examScore ?? 0} 分`)
    return
  }
  if (course.value.progress < 100) {
    ElMessage.warning('请先完成全部学习进度后再进入考试')
    return
  }
  router.push(`/exam/${course.value.examId}`)
}

async function downloadMaterial(item: MaterialItem) {
  try {
    const apiPath = item.downloadUrl.replace(/^\/api/, '')
    const response = await http.get(apiPath, { responseType: 'blob' })
    const blobUrl = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = blobUrl
    link.download = item.fileName
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(blobUrl)
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '资料下载失败')
  }
}

onMounted(fetchCourseDetail)
onBeforeUnmount(() => stopStudy(true))
</script>

<template>
  <div v-if="course" class="course-detail-container">
    <div class="hero-card">
      <div class="video-panel">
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

        <div v-if="selectedChapter" class="chapter-summary">
          <div>
            <h3>{{ selectedChapter.name }}</h3>
            <p>{{ selectedChapter.description || '暂无章节简介' }}</p>
          </div>
          <el-tag>{{ selectedChapter.durationMinutes }} 分钟</el-tag>
        </div>
      </div>

      <div class="info-section">
        <div class="tag-row">
          <el-tag effect="plain">{{ course.type }}</el-tag>
          <el-tag type="success" effect="plain">{{ course.category }}</el-tag>
          <el-tag :type="course.examPassed ? 'success' : 'warning'" effect="plain">
            {{ course.examPassed ? '考试已通过' : course.examAttempted ? '已考试待通过' : '未考试' }}
          </el-tag>
        </div>
        <h2>{{ course.name }}</h2>
        <p class="teacher">授课讲师：{{ course.teacherName }}</p>
        <p class="summary">{{ course.description || '暂无详细介绍' }}</p>

        <div class="progress-block">
          <div class="progress-text">
            <span>学习进度</span>
            <strong>{{ course.progress }}%</strong>
          </div>
          <el-progress :percentage="course.progress" :stroke-width="10" />

          <div class="progress-text sub">
            <span>当前章节进度</span>
            <strong>{{ Math.round(selectedChapterProgress) }}%</strong>
          </div>
          <el-progress :percentage="Math.round(selectedChapterProgress)" :stroke-width="10" />

          <p class="status-text">当前状态：{{ course.examPassed ? '考试通过' : getStatusLabel(course.status) }}</p>
          <p class="status-text">考试成绩：{{ course.examAttempted ? `${course.examScore ?? 0} 分` : '暂无成绩' }}</p>
        </div>

        <div class="action-buttons">
          <el-button type="primary" size="large" class="action-btn" :loading="syncing" @click="handleEnrollOrStudy">
            {{ studyButtonText }}
          </el-button>
          <el-button size="large" class="action-btn" @click="syncProgress(true)">
            手动同步进度
          </el-button>
          <el-button
            size="large"
            class="action-btn"
            :disabled="!course.examId || course.progress < 100 || course.examPassed"
            @click="handleExam"
          >
            {{ examButtonText }}
          </el-button>
        </div>

        <el-alert
          type="info"
          :closable="false"
          title="当前页面支持播放外部视频链接，并在学习停留期间自动同步课程进度；考试通过后会锁定重考入口并展示课程成绩。"
        />
      </div>
    </div>

    <div class="content-layout">
      <section class="panel chapter-panel">
        <div class="panel-title">课程章节</div>
        <div v-if="course.chapters.length" class="chapter-list">
          <button
            v-for="(chapter, index) in course.chapters"
            :key="chapter.id"
            type="button"
            class="chapter-item"
            :class="{ active: chapter.id === selectedChapterId }"
            @click="handleChapterSelect(chapter.id)"
          >
            <div>
              <strong>第{{ index + 1 }}章 {{ chapter.name }}</strong>
              <p>{{ chapter.description }}</p>
            </div>
            <span>{{ chapter.durationMinutes }} 分钟</span>
          </button>
        </div>
        <el-empty v-else description="暂无章节内容" />
      </section>

      <section class="panel learning-panel">
        <div class="panel-title">学习说明</div>
        <template v-if="selectedChapter">
          <div class="chapter-tip">
            <el-icon><VideoPlay /></el-icon>
            <span>当前视频地址：{{ selectedChapter.videoUrl }}</span>
          </div>
          <el-alert
            type="info"
            :closable="false"
            title="点击“开始学习”后会按当前章节时长自动累计学习进度，达到 100% 后即可进入考试。"
          />
        </template>
        <el-empty v-else description="请选择章节开始学习" />
      </section>
    </div>

    <div class="content-layout">
      <section class="panel material-panel">
        <div class="panel-title">课程资料</div>
        <div v-if="course.materials.length" class="list-block">
          <div v-for="material in course.materials" :key="material.attachmentId" class="list-card material-card">
            <div>
              <strong>{{ material.fileName }}</strong>
              <p>{{ material.chapterName }} · {{ material.fileType }} · {{ formatFileSize(material.fileSize) }}</p>
            </div>
            <el-button type="primary" plain @click="downloadMaterial(material)">下载资料</el-button>
          </div>
        </div>
        <el-empty v-else description="当前课程暂无资料" />
      </section>
    </div>

    <div class="content-layout lower-layout">
      <section class="panel note-panel">
        <div class="panel-title">我的笔记</div>
        <el-input
          v-model="noteForm.content"
          type="textarea"
          :rows="4"
          placeholder="记录当前学习要点、重点摘要或个人思考"
        />
        <div class="form-actions">
          <el-button type="primary" :loading="savingNote" @click="submitNote">保存笔记</el-button>
        </div>

        <div v-if="course.notes.length" class="list-block">
          <div v-for="note in course.notes" :key="note.id" class="list-card">
            <p>{{ note.content }}</p>
            <span>{{ formatDate(note.createdAt) }}</span>
          </div>
        </div>
        <el-empty v-else description="暂无笔记，开始记录学习内容吧" />
      </section>

      <section class="panel comment-panel">
        <div class="panel-title">课程评论</div>
        <div class="comment-editor">
          <el-rate v-model="commentForm.rating" />
          <el-checkbox v-model="commentForm.anonymous">匿名发布</el-checkbox>
        </div>
        <el-input
          v-model="commentForm.content"
          type="textarea"
          :rows="4"
          placeholder="写下你对本课程的评价和建议"
        />
        <div class="form-actions">
          <el-button type="primary" :loading="savingComment" @click="submitComment">发布评论</el-button>
        </div>

        <div v-if="course.comments.length" class="list-block">
          <div v-for="comment in course.comments" :key="comment.id" class="list-card">
            <div class="comment-head">
              <strong>{{ comment.author }}</strong>
              <el-rate :model-value="comment.rating" disabled />
            </div>
            <p>{{ comment.content }}</p>
            <span>{{ formatDate(comment.createdAt) }}</span>
          </div>
        </div>
        <el-empty v-else description="暂无评论，欢迎留下第一条反馈" />
      </section>
    </div>
  </div>
</template>

<style scoped>
.course-detail-container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 40px 32px 56px;
}

.hero-card,
.panel {
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 14px 40px rgba(15, 23, 42, 0.08);
}

.hero-card {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 32px;
  padding: 28px;
  margin-bottom: 28px;
}

.video-panel {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.player-box {
  width: 100%;
  aspect-ratio: 16 / 9;
  background: #0f172a;
  border-radius: 18px;
  overflow: hidden;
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

.chapter-summary,
.chapter-tip {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  border-radius: 16px;
  background: #f8fafc;
}

.chapter-summary h3 {
  margin: 0 0 8px;
  color: #111827;
}

.chapter-summary p,
.chapter-tip span {
  margin: 0;
  color: #475569;
  line-height: 1.7;
}

.info-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.tag-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.info-section h2 {
  margin: 0;
  font-size: 30px;
  color: #111827;
}

.teacher {
  margin: 0;
  font-size: 16px;
  color: #4b5563;
}

.summary {
  margin: 0;
  line-height: 1.8;
  color: #374151;
}

.progress-block {
  margin-top: 4px;
  padding: 18px 20px;
  border-radius: 16px;
  background: #f8fafc;
}

.progress-text {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  color: #1f2937;
}

.progress-text.sub {
  margin-top: 14px;
}

.progress-text strong {
  font-size: 24px;
}

.status-text {
  margin: 12px 0 0;
  color: #64748b;
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: auto;
}

.action-btn {
  min-width: 180px;
  border-radius: 999px;
}

.content-layout {
  display: grid;
  grid-template-columns: 0.95fr 1.05fr;
  gap: 24px;
  margin-bottom: 24px;
}

.lower-layout {
  align-items: start;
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
  transition: 0.2s ease;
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

.chapter-tip {
  align-items: center;
  margin-bottom: 18px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  margin: 14px 0 20px;
}

.comment-editor {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.list-block {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.list-card {
  padding: 16px 18px;
  border-radius: 14px;
  background: #f8fafc;
}

.list-card p {
  margin: 0 0 10px;
  line-height: 1.75;
  color: #1f2937;
}

.list-card span {
  color: #64748b;
  font-size: 13px;
}

.comment-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 10px;
}

.material-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.material-card strong {
  display: block;
  margin-bottom: 8px;
  color: #111827;
}

@media (max-width: 1080px) {
  .hero-card,
  .content-layout {
    grid-template-columns: 1fr;
  }
}
</style>
