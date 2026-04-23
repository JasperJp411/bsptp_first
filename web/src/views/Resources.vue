<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '../store/user'

type TeacherItem = {
  id: number
  name: string
  email: string
  phone?: string | null
  title?: string | null
  experience?: string | null
  position?: string | null
  description?: string | null
  createdAt: string
}

type CourseItem = {
  id: number
  name: string
  description?: string | null
  type?: string | null
  category?: string | null
  durationHours: number
  teacherId: number
  teacherName: string
  examId?: number | null
}

type QuestionItem = {
  id: number
  content: string
  type: string
  difficulty: string
  options: string[]
  answer: string
}

type ExamQuestionConfig = {
  questionId: number
  questionTitle: string
  questionType: string
  score: number
}

type ExamItem = {
  id: number
  name: string
  description?: string | null
  courseId: number
  courseName: string
  durationMinutes: number
  totalScore: number
  passScore: number
  questionCount: number
  questions: ExamQuestionConfig[]
}

type ChapterItem = {
  id: number
  courseId: number
  courseName: string
  chapterName: string
  sortNum: number
  description?: string | null
  durationMinutes: number
  videoUrl?: string | null
}

type MaterialItem = {
  attachmentId: number
  courseId: number
  courseName: string
  chapterId: number
  chapterName: string
  fileId: number
  fileName: string
  fileType: string
  fileSize: number
  downloadUrl: string
  createdAt: string
}

const activeTab = ref('teachers')
const loading = ref(false)
const teachers = ref<TeacherItem[]>([])
const courses = ref<CourseItem[]>([])
const questions = ref<QuestionItem[]>([])
const exams = ref<ExamItem[]>([])
const chapters = ref<ChapterItem[]>([])
const materials = ref<MaterialItem[]>([])
const chapterCourseId = ref<number | undefined>()
const materialCourseId = ref<number | undefined>()
const materialChapterId = ref<number | undefined>()
const uploading = ref(false)

const teacherDialogVisible = ref(false)
const courseDialogVisible = ref(false)
const questionDialogVisible = ref(false)
const examDialogVisible = ref(false)
const chapterDialogVisible = ref(false)
const submitting = ref(false)

const editingTeacherId = ref<number | null>(null)
const editingCourseId = ref<number | null>(null)
const editingQuestionId = ref<number | null>(null)
const editingExamId = ref<number | null>(null)
const editingChapterId = ref<number | null>(null)

const teacherForm = reactive({
  name: '',
  email: '',
  phone: '',
  title: '',
  experience: '',
  position: '',
  description: '',
})

const courseForm = reactive({
  name: '',
  description: '',
  type: 'PUBLIC',
  category: '',
  durationHours: 8,
  teacherId: undefined as number | undefined,
})

const questionForm = reactive({
  content: '',
  type: 'SINGLE',
  difficulty: 'medium',
  optionsText: '',
  answer: '',
})

const examForm = reactive({
  courseId: undefined as number | undefined,
  name: '',
  description: '',
  durationMinutes: 30,
  passScore: 60,
  selectedQuestionIds: [] as number[],
  scoreMap: {} as Record<number, number>,
})

const chapterForm = reactive({
  courseId: undefined as number | undefined,
  chapterName: '',
  sortNum: 1,
  description: '',
  durationMinutes: 30,
  videoUrl: '',
})

const selectedExamQuestions = computed(() =>
  questions.value
    .filter((question) => examForm.selectedQuestionIds.includes(question.id))
    .map((question) => ({
      ...question,
      score: examForm.scoreMap[question.id] ?? 10,
    })),
)

const calculatedTotalScore = computed(() =>
  selectedExamQuestions.value.reduce((sum, item) => sum + (item.score || 0), 0),
)

const filteredMaterialChapters = computed(() =>
  chapters.value.filter((chapter) => !materialCourseId.value || chapter.courseId === materialCourseId.value),
)

const filteredChapterRows = computed(() =>
  chapters.value.filter((chapter) => !chapterCourseId.value || chapter.courseId === chapterCourseId.value),
)

watch(materialCourseId, (courseId) => {
  const available = chapters.value.filter((chapter) => !courseId || chapter.courseId === courseId)
  if (!available.some((chapter) => chapter.id === materialChapterId.value)) {
    materialChapterId.value = available[0]?.id
  }
})

function formatDate(value?: string | null) {
  return value ? new Date(value).toLocaleString() : '-'
}

function resetTeacherForm() {
  editingTeacherId.value = null
  teacherForm.name = ''
  teacherForm.email = ''
  teacherForm.phone = ''
  teacherForm.title = ''
  teacherForm.experience = ''
  teacherForm.position = ''
  teacherForm.description = ''
}

function resetCourseForm() {
  editingCourseId.value = null
  courseForm.name = ''
  courseForm.description = ''
  courseForm.type = 'PUBLIC'
  courseForm.category = ''
  courseForm.durationHours = 8
  courseForm.teacherId = teachers.value[0]?.id
}

function resetQuestionForm() {
  editingQuestionId.value = null
  questionForm.content = ''
  questionForm.type = 'SINGLE'
  questionForm.difficulty = 'medium'
  questionForm.optionsText = ''
  questionForm.answer = ''
}

function resetExamForm() {
  editingExamId.value = null
  examForm.courseId = courses.value[0]?.id
  examForm.name = ''
  examForm.description = ''
  examForm.durationMinutes = 30
  examForm.passScore = 60
  examForm.selectedQuestionIds = []
  examForm.scoreMap = {}
}

function resetChapterForm() {
  editingChapterId.value = null
  chapterForm.courseId = courses.value[0]?.id
  chapterForm.chapterName = ''
  chapterForm.sortNum = 1
  chapterForm.description = ''
  chapterForm.durationMinutes = 30
  chapterForm.videoUrl = ''
}

async function fetchAll() {
  loading.value = true
  try {
    const [teacherRes, courseRes, questionRes, examRes, chapterRes, materialRes] = await Promise.all([
      http.get<TeacherItem[]>('/admin/teachers'),
      http.get<CourseItem[]>('/admin/courses/resources'),
      http.get<QuestionItem[]>('/admin/questions'),
      http.get<ExamItem[]>('/admin/exams/manage'),
      http.get<ChapterItem[]>('/admin/chapters'),
      http.get<MaterialItem[]>('/admin/materials'),
    ])
    teachers.value = teacherRes.data
    courses.value = courseRes.data
    questions.value = questionRes.data
    exams.value = examRes.data
    chapters.value = chapterRes.data
    materials.value = materialRes.data
    chapterCourseId.value = chapterCourseId.value ?? courseRes.data[0]?.id
    materialCourseId.value = materialCourseId.value ?? courseRes.data[0]?.id
    if (!materialChapterId.value) {
      materialChapterId.value = chapterRes.data.find((chapter) => chapter.courseId === materialCourseId.value)?.id ?? chapterRes.data[0]?.id
    }
  } finally {
    loading.value = false
  }
}

function openCreateChapter() {
  resetChapterForm()
  chapterForm.courseId = chapterCourseId.value ?? courses.value[0]?.id
  chapterDialogVisible.value = true
}

function openEditChapter(item: ChapterItem) {
  editingChapterId.value = item.id
  chapterForm.courseId = item.courseId
  chapterForm.chapterName = item.chapterName
  chapterForm.sortNum = item.sortNum
  chapterForm.description = item.description || ''
  chapterForm.durationMinutes = item.durationMinutes
  chapterForm.videoUrl = item.videoUrl || ''
  chapterDialogVisible.value = true
}

async function submitChapter() {
  submitting.value = true
  try {
    const payload = { ...chapterForm }
    if (editingChapterId.value) {
      await http.put(`/admin/chapters/${editingChapterId.value}`, payload)
      ElMessage.success('章节已更新')
    } else {
      await http.post('/admin/chapters', payload)
      ElMessage.success('章节已创建')
    }
    chapterDialogVisible.value = false
    await fetchAll()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

function openCreateTeacher() {
  resetTeacherForm()
  teacherDialogVisible.value = true
}

function openEditTeacher(item: TeacherItem) {
  editingTeacherId.value = item.id
  teacherForm.name = item.name
  teacherForm.email = item.email
  teacherForm.phone = item.phone || ''
  teacherForm.title = item.title || ''
  teacherForm.experience = item.experience || ''
  teacherForm.position = item.position || ''
  teacherForm.description = item.description || ''
  teacherDialogVisible.value = true
}

async function submitTeacher() {
  submitting.value = true
  try {
    const payload = { ...teacherForm }
    if (editingTeacherId.value) {
      await http.put(`/admin/teachers/${editingTeacherId.value}`, payload)
      ElMessage.success('讲师已更新')
    } else {
      await http.post('/admin/teachers', payload)
      ElMessage.success('讲师已创建')
    }
    teacherDialogVisible.value = false
    await fetchAll()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

function openCreateCourse() {
  resetCourseForm()
  courseDialogVisible.value = true
}

function openEditCourse(item: CourseItem) {
  editingCourseId.value = item.id
  courseForm.name = item.name
  courseForm.description = item.description || ''
  courseForm.type = item.type || 'PUBLIC'
  courseForm.category = item.category || ''
  courseForm.durationHours = item.durationHours
  courseForm.teacherId = item.teacherId
  courseDialogVisible.value = true
}

async function submitCourse() {
  submitting.value = true
  try {
    const payload = { ...courseForm }
    if (editingCourseId.value) {
      await http.put(`/admin/courses/resources/${editingCourseId.value}`, payload)
      ElMessage.success('课程已更新')
    } else {
      await http.post('/admin/courses/resources', payload)
      ElMessage.success('课程已创建')
    }
    courseDialogVisible.value = false
    await fetchAll()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

function openCreateQuestion() {
  resetQuestionForm()
  questionDialogVisible.value = true
}

function openEditQuestion(item: QuestionItem) {
  editingQuestionId.value = item.id
  questionForm.content = item.content
  questionForm.type = item.type
  questionForm.difficulty = item.difficulty
  questionForm.optionsText = item.options.join('，')
  questionForm.answer = item.answer
  questionDialogVisible.value = true
}

async function submitQuestion() {
  submitting.value = true
  try {
    const options = questionForm.optionsText
      .split(/[,，\n]/)
      .map((item) => item.trim())
      .filter(Boolean)
    const payload = {
      content: questionForm.content,
      type: questionForm.type,
      difficulty: questionForm.difficulty,
      options,
      answer: questionForm.answer,
    }
    if (editingQuestionId.value) {
      await http.put(`/admin/questions/${editingQuestionId.value}`, payload)
      ElMessage.success('题目已更新')
    } else {
      await http.post('/admin/questions', payload)
      ElMessage.success('题目已创建')
    }
    questionDialogVisible.value = false
    await fetchAll()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

function toggleExamQuestion(questionId: number, checked: boolean) {
  if (checked) {
    if (!examForm.selectedQuestionIds.includes(questionId)) {
      examForm.selectedQuestionIds.push(questionId)
    }
    examForm.scoreMap[questionId] = examForm.scoreMap[questionId] ?? 10
    return
  }
  examForm.selectedQuestionIds = examForm.selectedQuestionIds.filter((id) => id !== questionId)
  delete examForm.scoreMap[questionId]
}

function openCreateExam() {
  resetExamForm()
  examDialogVisible.value = true
}

function openEditExam(item: ExamItem) {
  editingExamId.value = item.id
  examForm.courseId = item.courseId
  examForm.name = item.name
  examForm.description = item.description || ''
  examForm.durationMinutes = item.durationMinutes
  examForm.passScore = item.passScore
  examForm.selectedQuestionIds = item.questions.map((question) => question.questionId)
  examForm.scoreMap = Object.fromEntries(item.questions.map((question) => [question.questionId, question.score]))
  examDialogVisible.value = true
}

async function submitExam() {
  if (!examForm.selectedQuestionIds.length) {
    ElMessage.warning('请至少选择一道题目')
    return
  }

  submitting.value = true
  try {
    const payload = {
      courseId: examForm.courseId,
      name: examForm.name,
      description: examForm.description,
      durationMinutes: examForm.durationMinutes,
      passScore: examForm.passScore,
      questions: examForm.selectedQuestionIds.map((questionId) => ({
        questionId,
        score: Number(examForm.scoreMap[questionId] || 10),
      })),
    }
    if (editingExamId.value) {
      await http.put(`/admin/exams/manage/${editingExamId.value}`, payload)
      ElMessage.success('考试已更新')
    } else {
      await http.post('/admin/exams/manage', payload)
      ElMessage.success('考试已创建')
    }
    examDialogVisible.value = false
    await fetchAll()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

function formatFileSize(size: number) {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

async function uploadMaterialFile(option: any) {
  if (!materialChapterId.value) {
    ElMessage.warning('请先选择章节后再上传资料')
    return
  }

  const formData = new FormData()
  formData.append('chapterId', String(materialChapterId.value))
  formData.append('file', option.file)

  uploading.value = true
  try {
    await http.post('/admin/materials/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    ElMessage.success('资料上传成功')
    await fetchAll()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '上传失败')
  } finally {
    uploading.value = false
  }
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
    ElMessage.error(error.response?.data?.message || '下载失败')
  }
}

onMounted(() => {
  void fetchAll()
})
</script>

<template>
  <div class="resources-page" v-loading="loading">
    <div class="page-head">
      <div>
        <h2>资源管理</h2>
        <p>集中管理讲师、课程、题库和考试配置，作为可演示版后台运营入口。</p>
      </div>
      <el-button @click="fetchAll">刷新数据</el-button>
    </div>

    <el-tabs v-model="activeTab" class="resource-tabs">
      <el-tab-pane label="讲师管理" name="teachers">
        <div class="toolbar">
          <el-button type="primary" @click="openCreateTeacher">新增讲师</el-button>
        </div>
        <el-table :data="teachers" style="width: 100%">
          <el-table-column prop="name" label="姓名" min-width="120" />
          <el-table-column prop="email" label="邮箱" min-width="220" />
          <el-table-column prop="title" label="职称" min-width="120" />
          <el-table-column prop="position" label="岗位" min-width="120" />
          <el-table-column label="创建时间" min-width="180">
            <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditTeacher(row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="课程管理" name="courses">
        <div class="toolbar">
          <el-button type="primary" @click="openCreateCourse">新增课程</el-button>
        </div>
        <el-table :data="courses" style="width: 100%">
          <el-table-column prop="name" label="课程名称" min-width="180" />
          <el-table-column prop="teacherName" label="讲师" min-width="120" />
          <el-table-column prop="type" label="类型" min-width="100" />
          <el-table-column prop="category" label="分类" min-width="120" />
          <el-table-column prop="durationHours" label="学时" width="90" align="center" />
          <el-table-column label="考试" width="100" align="center">
            <template #default="{ row }">{{ row.examId ? '已关联' : '未配置' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditCourse(row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="章节管理" name="chapters">
        <div class="toolbar toolbar-left">
          <el-select v-model="chapterCourseId" placeholder="选择课程" class="filter-select">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
          <el-button type="primary" @click="openCreateChapter">新增章节</el-button>
        </div>
        <el-table :data="filteredChapterRows" style="width: 100%">
          <el-table-column prop="courseName" label="课程" min-width="160" />
          <el-table-column prop="sortNum" label="排序" width="90" align="center" />
          <el-table-column prop="chapterName" label="章节名称" min-width="180" />
          <el-table-column prop="durationMinutes" label="时长" width="100" align="center" />
          <el-table-column prop="videoUrl" label="视频链接" min-width="260" show-overflow-tooltip />
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditChapter(row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="题库管理" name="questions">
        <div class="toolbar">
          <el-button type="primary" @click="openCreateQuestion">新增题目</el-button>
        </div>
        <el-table :data="questions" style="width: 100%">
          <el-table-column prop="content" label="题干" min-width="280" show-overflow-tooltip />
          <el-table-column prop="type" label="题型" width="100" align="center" />
          <el-table-column prop="difficulty" label="难度" width="100" align="center" />
          <el-table-column prop="answer" label="答案" min-width="180" show-overflow-tooltip />
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditQuestion(row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="考试管理" name="exams">
        <div class="toolbar">
          <el-button type="primary" @click="openCreateExam">新增考试</el-button>
        </div>
        <el-table :data="exams" style="width: 100%">
          <el-table-column prop="name" label="考试名称" min-width="180" />
          <el-table-column prop="courseName" label="所属课程" min-width="180" />
          <el-table-column prop="durationMinutes" label="时长" width="90" align="center" />
          <el-table-column prop="questionCount" label="题数" width="90" align="center" />
          <el-table-column prop="totalScore" label="总分" width="90" align="center" />
          <el-table-column prop="passScore" label="及格线" width="90" align="center" />
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditExam(row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="资料管理" name="materials">
        <div class="toolbar toolbar-left">
          <el-select v-model="materialCourseId" placeholder="选择课程" class="filter-select">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
          <el-select v-model="materialChapterId" placeholder="选择章节" class="filter-select">
            <el-option
              v-for="chapter in filteredMaterialChapters"
              :key="chapter.id"
              :label="`第${chapter.sortNum}章 ${chapter.chapterName}`"
              :value="chapter.id"
            />
          </el-select>
          <el-upload
            :show-file-list="false"
            :http-request="uploadMaterialFile"
            :disabled="uploading || !materialChapterId"
          >
            <el-button type="primary" :loading="uploading">上传课程资料</el-button>
          </el-upload>
        </div>
        <el-table :data="materials.filter((item) => !materialCourseId || item.courseId === materialCourseId)" style="width: 100%">
          <el-table-column prop="courseName" label="课程" min-width="160" />
          <el-table-column prop="chapterName" label="章节" min-width="180" />
          <el-table-column prop="fileName" label="文件名" min-width="220" show-overflow-tooltip />
          <el-table-column prop="fileType" label="类型" min-width="160" show-overflow-tooltip />
          <el-table-column label="大小" width="110" align="center">
            <template #default="{ row }">{{ formatFileSize(row.fileSize) }}</template>
          </el-table-column>
          <el-table-column label="上传时间" min-width="180">
            <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="downloadMaterial(row)">下载</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="teacherDialogVisible" :title="editingTeacherId ? '编辑讲师' : '新增讲师'" width="680px">
      <el-form label-width="92px">
        <div class="dialog-grid">
          <el-form-item label="姓名"><el-input v-model="teacherForm.name" /></el-form-item>
          <el-form-item label="邮箱"><el-input v-model="teacherForm.email" /></el-form-item>
          <el-form-item label="手机号"><el-input v-model="teacherForm.phone" /></el-form-item>
          <el-form-item label="职称"><el-input v-model="teacherForm.title" /></el-form-item>
          <el-form-item label="经验"><el-input v-model="teacherForm.experience" /></el-form-item>
          <el-form-item label="岗位"><el-input v-model="teacherForm.position" /></el-form-item>
        </div>
        <el-form-item label="简介"><el-input v-model="teacherForm.description" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="teacherDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitTeacher">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="courseDialogVisible" :title="editingCourseId ? '编辑课程' : '新增课程'" width="680px">
      <el-form label-width="92px">
        <div class="dialog-grid">
          <el-form-item label="课程名"><el-input v-model="courseForm.name" /></el-form-item>
          <el-form-item label="讲师">
            <el-select v-model="courseForm.teacherId" style="width: 100%">
              <el-option v-for="teacher in teachers" :key="teacher.id" :label="teacher.name" :value="teacher.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="类型">
            <el-select v-model="courseForm.type" style="width: 100%">
              <el-option label="公开课" value="PUBLIC" />
              <el-option label="必修课" value="REQUIRED" />
              <el-option label="计划培训" value="PLAN" />
            </el-select>
          </el-form-item>
          <el-form-item label="分类"><el-input v-model="courseForm.category" /></el-form-item>
          <el-form-item label="学时"><el-input-number v-model="courseForm.durationHours" :min="1" :max="200" /></el-form-item>
        </div>
        <el-form-item label="简介"><el-input v-model="courseForm.description" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="courseDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCourse">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="questionDialogVisible" :title="editingQuestionId ? '编辑题目' : '新增题目'" width="760px">
      <el-form label-width="92px">
        <div class="dialog-grid">
          <el-form-item label="题型">
            <el-select v-model="questionForm.type" style="width: 100%">
              <el-option label="单选题" value="SINGLE" />
              <el-option label="填空题" value="FILL_IN" />
            </el-select>
          </el-form-item>
          <el-form-item label="难度">
            <el-select v-model="questionForm.difficulty" style="width: 100%">
              <el-option label="简单" value="easy" />
              <el-option label="中等" value="medium" />
              <el-option label="困难" value="hard" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="题干"><el-input v-model="questionForm.content" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="选项">
          <el-input
            v-model="questionForm.optionsText"
            type="textarea"
            :rows="3"
            placeholder="单选题可输入多个选项，用逗号或换行分隔"
          />
        </el-form-item>
        <el-form-item label="答案"><el-input v-model="questionForm.answer" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="questionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitQuestion">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="chapterDialogVisible" :title="editingChapterId ? '编辑章节' : '新增章节'" width="760px">
      <el-form label-width="92px">
        <div class="dialog-grid">
          <el-form-item label="课程">
            <el-select v-model="chapterForm.courseId" style="width: 100%">
              <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="章节名称"><el-input v-model="chapterForm.chapterName" /></el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="chapterForm.sortNum" :min="1" :max="99" />
          </el-form-item>
          <el-form-item label="时长">
            <el-input-number v-model="chapterForm.durationMinutes" :min="1" :max="300" />
          </el-form-item>
        </div>
        <el-form-item label="视频链接"><el-input v-model="chapterForm.videoUrl" placeholder="支持 bilibili / mp4 / 其他外部视频链接" /></el-form-item>
        <el-form-item label="章节说明"><el-input v-model="chapterForm.description" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitChapter">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="examDialogVisible" :title="editingExamId ? '编辑考试' : '新增考试'" width="980px">
      <el-form label-width="92px">
        <div class="dialog-grid">
          <el-form-item label="考试名称"><el-input v-model="examForm.name" /></el-form-item>
          <el-form-item label="课程">
            <el-select v-model="examForm.courseId" style="width: 100%">
              <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="时长">
            <el-input-number v-model="examForm.durationMinutes" :min="1" :max="300" />
          </el-form-item>
          <el-form-item label="及格线">
            <el-input-number v-model="examForm.passScore" :min="1" :max="300" />
          </el-form-item>
        </div>
        <el-form-item label="说明"><el-input v-model="examForm.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>

      <div class="exam-builder">
        <div class="builder-head">
          <strong>题库选题</strong>
          <span>已选 {{ examForm.selectedQuestionIds.length }} 题，当前总分 {{ calculatedTotalScore }}</span>
        </div>
        <el-table :data="questions" size="small" style="width: 100%">
          <el-table-column label="选择" width="72" align="center">
            <template #default="{ row }">
              <el-checkbox
                :model-value="examForm.selectedQuestionIds.includes(row.id)"
                @change="toggleExamQuestion(row.id, $event)"
              />
            </template>
          </el-table-column>
          <el-table-column prop="content" label="题干" min-width="320" show-overflow-tooltip />
          <el-table-column prop="type" label="题型" width="100" align="center" />
          <el-table-column label="分值" width="120" align="center">
            <template #default="{ row }">
              <el-input-number
                :model-value="examForm.scoreMap[row.id] ?? 10"
                :min="1"
                :max="100"
                :disabled="!examForm.selectedQuestionIds.includes(row.id)"
                @update:model-value="examForm.scoreMap[row.id] = Number($event || 10)"
              />
            </template>
          </el-table-column>
        </el-table>
      </div>

      <template #footer>
        <el-button @click="examDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitExam">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.resources-page {
  padding: 28px 32px 40px;
  max-width: 1360px;
  margin: 0 auto;
}

.page-head,
.resource-tabs {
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

.resource-tabs {
  padding: 8px 20px 20px;
}

.toolbar {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.toolbar-left {
  justify-content: flex-start;
  flex-wrap: wrap;
}

.filter-select {
  width: 240px;
}

.dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.exam-builder {
  margin-top: 12px;
}

.builder-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  color: #111827;
}

:deep(.el-tabs__content) {
  padding-top: 8px;
}

@media (max-width: 960px) {
  .dialog-grid {
    grid-template-columns: 1fr;
  }

  .page-head,
  .builder-head {
    display: block;
  }
}
</style>
