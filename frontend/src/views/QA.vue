<template>
  <div class="qa-page">
    <section class="content-section">
      <div class="container">
        <div class="section-header ">
          <div class="mascot-header">
            <img :src="mascotImg" :alt="t('common.mascotName')" class="mascot-avatar" />
            <div class="header-text">
              <h2>{{ t('qa.title') }}</h2>
              <p>{{ t('qa.subtitle') }}</p>
            </div>
          </div>
        </div>

        <a-tabs v-model:activeKey="tab" centered class="qa-tabs  reveal-delay-1">
          <a-tab-pane key="quiz" :tab="t('qa.tabQuiz')">
            <div class="mascot-intro">
              <img :src="mascotImg" :alt="t('common.mascotName')" class="mascot-small" />
              <p class="mascot-speech">{{ t('qa.mascotQuizIntro') }}</p>
            </div>
            <div v-if="quizPhase === 'start'" class="quiz-start">
              <p class="quiz-hint">{{ t('qa.quizHint') }}</p>
              <a-button type="primary" size="large" @click="startQuiz">{{ t('qa.startQuiz') }}</a-button>
            </div>
            <div v-else-if="quizPhase === 'doing'" class="quiz-doing">
              <div class="quiz-progress">{{ t('qa.questionN', { current: currentIndex + 1, total: questions.length }) }}</div>
              <a-card v-if="currentQuestion" class="quiz-card" :bordered="true">
                <h3 class="quiz-question">{{ currentQuestion.question }}</h3>
                <a-tag color="default" class="quiz-type-tag">{{ typeLabel(currentQuestion.type, t) }}</a-tag>
                <!-- 单选 -->
                <div v-if="currentQuestion.type === 'single'" class="options">
                  <a-button
                    v-for="(opt, idx) in currentQuestion.options"
                    :key="idx"
                    block
                    class="opt-btn"
                    :type="showResult && currentQuestion.correctIndex === idx ? 'primary' : selectedIndex === idx ? 'primary' : 'default'"
                    :danger="showResult && selectedIndex === idx && !correct"
                    :disabled="showResult"
                    @click="selectSingle(idx)"
                  >{{ String.fromCharCode(65 + idx) }}. {{ opt }}</a-button>
                </div>
                <!-- 多选 -->
                <div v-else-if="currentQuestion.type === 'multiple'" class="options">
                  <a-checkbox-group v-model:value="selectedIndices" :disabled="showResult" class="opt-group">
                    <div v-for="(opt, idx) in currentQuestion.options" :key="idx" class="opt-check">
                      <a-checkbox :value="idx">{{ String.fromCharCode(65 + idx) }}. {{ opt }}</a-checkbox>
                    </div>
                  </a-checkbox-group>
                  <a-button type="primary" :disabled="showResult || selectedIndices.length === 0" @click="submitCurrent">{{ t('qa.submit') }}</a-button>
                </div>
                <!-- 填字 -->
                <div v-else-if="currentQuestion.type === 'fill'" class="fill-wrap">
                  <a-input v-model:value="fillText" :placeholder="t('qa.fillPlaceholder')" :disabled="showResult" allow-clear class="fill-input" />
                  <a-button type="primary" :disabled="showResult || !fillText.trim()" @click="submitCurrent">{{ t('qa.submit') }}</a-button>
                </div>
                <div v-if="showResult" class="result-feedback">
                  <a-typography-text :type="correct ? 'success' : 'danger'" strong>{{ correct ? t('qa.correct') : t('qa.wrong') }}</a-typography-text>
                  <a-typography-text v-if="correct && points > 0" type="secondary" class="points-get">{{ t('qa.pointsGet', { n: points }) }}</a-typography-text>
                  <a-button v-if="!correct && !answerViewed" size="small" @click="viewAnswer">{{ t('qa.viewAnswer') }}</a-button>
                  <div v-if="answerViewed || correct" class="correct-answer">
                    {{ t('qa.correctAnswer') }}<template v-if="currentQuestion.type === 'single'">{{ currentQuestion.options && currentQuestion.options[currentQuestion.correctIndex] }}</template>
                    <template v-else-if="currentQuestion.type === 'multiple'">(多选) {{ (currentQuestion.correctIndices || []).map(i => currentQuestion.options && currentQuestion.options[i]).join('、') }}</template>
                    <template v-else>{{ currentQuestion.correctText }}</template>
                  </div>
                  <div v-if="(answerViewed || correct) && currentQuestion.explanation" class="question-explanation">
                    <span class="explanation-label">{{ t('qa.explanation') }}</span>{{ currentQuestion.explanation }}
                  </div>
                  <a-button type="primary" class="btn-next" @click="nextQuestion">{{ currentIndex + 1 < questions.length ? t('qa.nextQuestion') : t('qa.viewResult') }}</a-button>
                </div>
              </a-card>
            </div>
            <div v-else-if="quizPhase === 'result'" class="quiz-result">
              <h3>{{ t('qa.resultTitle') }}</h3>
              <p class="result-summary">{{ t('qa.resultSummary', { count: correctCount, points: sessionPoints }) }}</p>
              <p v-if="scoreInfo" class="total-score">{{ t('qa.totalScore', { total: scoreInfo.totalScore, daily: scoreInfo.dailyScore }) }}</p>
              <a-button type="primary" size="large" @click="quizPhase = 'start'">{{ t('qa.again') }}</a-button>
            </div>
          </a-tab-pane>
          <a-tab-pane key="library" :tab="t('qa.tabLibrary')">
            <div class="mascot-intro">
              <img :src="mascotImg" :alt="t('common.mascotName')" class="mascot-small" />
              <div class="mascot-bubble">
                <p class="mascot-speech">{{ t('qa.mascotLibraryIntro') }}</p>
              </div>
            </div>
            <div class="search-row">
              <div class="search-label">{{ t('qa.askMascot') }}</div>
              <a-input-search
                v-model:value="keyword"
                :placeholder="t('qa.searchPlaceholderMascot')"
                :enter-button="t('qa.searchBtn')"
                size="large"
                class="search-input"
                :loading="loading"
                @search="search"
              />
            </div>
            <div v-if="messages.length === 0 && !loading" class="ask-empty">
              {{ t('qa.askHint') }}
            </div>
            <a-spin :spinning="loading" :tip="t('common.loading')">
              <div class="qa-list">
                <div v-for="(item, idx) in messages" :key="idx" class="qa-item">
                  <a-card size="small" class="qa-item-card">
                    <div class="user-question">
                      <span class="q-icon">Q</span>
                      <span class="q-text">{{ item.question }}</span>
                    </div>
                    <div class="qa-item-header">
                      <img :src="mascotImg" :alt="t('common.mascotName')" class="mascot-mini" />
                      <span class="mascot-name">{{ t('common.mascotName') }}</span>
                    </div>
                    <div class="mascot-answer">
                      <span class="a-icon">A</span>
                      <div class="a-content markdown-body" v-html="renderMarkdown(item.answer)"></div>
                    </div>
                    <div v-if="item.references && item.references.length" class="reference-list">
                      <div class="reference-title">{{ t('qa.reference') }}</div>
                      <div v-for="ref in item.references" :key="ref.id" class="reference-item">
                        <div class="reference-source">{{ ref.source }}<span v-if="ref.title"> · {{ ref.title }}</span></div>
                        <div class="reference-snippet">{{ ref.snippet }}</div>
                      </div>
                    </div>
                    <a-alert
                      v-else-if="item.source === 'llm_fallback'"
                      type="warning"
                      show-icon
                      message="知识库暂时没有检索到足够相关的引用"
                      class="reference-alert"
                    />
                  </a-card>
                </div>
              </div>
            </a-spin>
          </a-tab-pane>
        </a-tabs>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { marked } from 'marked'
import { askMascot } from '../api/qa'
import { getQuizRandom, submitQuizAnswer, viewQuizAnswer, getQuizScore } from '../api/quiz'

const { t, locale } = useI18n()

const base = '/travel'
const mascotImg = base + '/images/棉棉1.png'

const tab = ref('quiz')
const messages = ref([])
const loading = ref(false)
const keyword = ref('')

// 答题状态
const quizPhase = ref('start') // start | doing | result
const questions = ref([])
const currentIndex = ref(0)
const selectedIndex = ref(-1)
const selectedIndices = ref([])
const fillText = ref('')
const showResult = ref(false)
const correct = ref(false)
const points = ref(0)
const answerViewed = ref(false)
const correctCount = ref(0)
const sessionPoints = ref(0)
const scoreInfo = ref(null)

const currentQuestion = computed(() => questions.value[currentIndex.value] || null)

function renderMarkdown(text) {
  return text ? marked(text) : ''
}

function typeLabel(type, tFn) {
  if (type === 'single') return tFn('qa.single')
  if (type === 'multiple') return tFn('qa.multiple')
  return tFn('qa.fill')
}

async function startQuiz() {
  try {
    questions.value = await getQuizRandom(5, locale.value)
    if (questions.value.length === 0) return
    currentIndex.value = 0
    selectedIndex.value = -1
    selectedIndices.value = []
    fillText.value = ''
    showResult.value = false
    answerViewed.value = false
    correctCount.value = 0
    sessionPoints.value = 0
    quizPhase.value = 'doing'
  } catch (e) {
    console.error(e)
  }
}

function selectSingle(idx) {
  if (showResult.value) return
  selectedIndex.value = idx
  const q = currentQuestion.value
  if (q && q.type === 'single') submitCurrent()
}

async function submitCurrent() {
  const q = currentQuestion.value
  if (!q) return
  let payload = { questionId: q.id }
  if (q.type === 'single') payload.selectedIndex = selectedIndex.value
  else if (q.type === 'multiple') payload.selectedIndices = [...selectedIndices.value].sort((a, b) => a - b)
  else payload.fillText = fillText.value
  payload.locale = locale.value
  try {
    const res = await submitQuizAnswer(payload)
    correct.value = res.correct === true
    points.value = res.points != null ? res.points : 0
    if (res.correct) {
      correctCount.value++
      sessionPoints.value += points.value
    }
    const q = currentQuestion.value
    if (q) {
      if (res.correct) {
        if (q.type === 'single') q.correctIndex = selectedIndex.value
        else if (q.type === 'multiple') q.correctIndices = [...selectedIndices.value]
        else if (q.type === 'fill') q.correctText = fillText.value
      }
      if (res.explanation) q.explanation = res.explanation
    }
    showResult.value = true
  } catch (e) {
    console.error(e)
    correct.value = false
    points.value = 0
    const q = currentQuestion.value
    if (q) {
      if (q.type === 'single') q.correctIndex = selectedIndex.value
      else if (q.type === 'multiple') q.correctIndices = [...selectedIndices.value]
      else if (q.type === 'fill') q.correctText = fillText.value
    }
    showResult.value = true
  }
}

async function viewAnswer() {
  const q = currentQuestion.value
  if (!q) return
  try {
    const res = await viewQuizAnswer(q.id, locale.value)
    if (q.type === 'single' && res.correctIndex != null) q.correctIndex = res.correctIndex
    else if (q.type === 'multiple' && res.correctIndices) q.correctIndices = res.correctIndices
    else if (q.type === 'fill' && res.correctText != null) q.correctText = res.correctText
    if (res.explanation) q.explanation = res.explanation
    answerViewed.value = true
  } catch (e) {
    console.error(e)
  }
}

function nextQuestion() {
  if (currentIndex.value + 1 < questions.value.length) {
    currentIndex.value++
    selectedIndex.value = -1
    selectedIndices.value = []
    fillText.value = ''
    showResult.value = false
    answerViewed.value = false
  } else {
    getQuizScore().then((info) => { scoreInfo.value = info }).catch(() => {})
    quizPhase.value = 'result'
  }
}

async function search() {
  const question = keyword.value.trim()
  if (!question || loading.value) return
  loading.value = true
  try {
    const data = await askMascot(question, locale.value)
    messages.value.unshift({
      question,
      answer: data.answer || t('qa.noAnswer'),
      references: Array.isArray(data.references) ? data.references : [],
      source: data.source,
    })
    keyword.value = ''
  } catch (e) {
    console.error(e)
    messages.value.unshift({
      question,
      answer: t('qa.kbOffline'),
      references: [],
      source: 'error',
    })
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.content-section { padding: 2rem 0; min-height: 60vh; }

.mascot-header { display: flex; align-items: center; justify-content: center; gap: 1rem; }
.mascot-avatar { width: 80px; height: 80px; border-radius: 50%; object-fit: cover; border: 3px solid #7f1d1d; box-shadow: 0 4px 12px rgba(127, 29, 29, 0.2); }
.header-text { text-align: left; }
.header-text h2 { color: var(--ant-color-primary); font-size: 1.75rem; margin: 0; }
.header-text p { color: rgba(0,0,0,0.65); margin: 0.25rem 0 0; }

.mascot-intro { display: flex; align-items: flex-start; gap: 0.75rem; margin-bottom: 1.5rem; padding: 1rem; background: linear-gradient(135deg, #fef3c7 0%, #fde68a 100%); border-radius: 12px; }
.mascot-small { width: 50px; height: 50px; border-radius: 50%; object-fit: cover; border: 2px solid #7f1d1d; flex-shrink: 0; }
.mascot-bubble { flex: 1; }
.mascot-speech { margin: 0; color: #78350f; font-size: 0.95rem; line-height: 1.5; }
.mascot-speech::before { content: '"'; }
.mascot-speech::after { content: '"'; }

.qa-tabs { max-width: 640px; margin: 0 auto; }
.qa-tabs :deep(.ant-tabs-nav) { margin-bottom: 1.5rem; }

.quiz-start { text-align: center; padding: 2rem; }
.quiz-hint { color: rgba(0,0,0,0.65); margin-bottom: 1.5rem; max-width: 480px; margin-left: auto; margin-right: auto; }
.quiz-doing { max-width: 560px; margin: 0 auto; }
.quiz-progress { color: var(--ant-color-primary); font-weight: 600; margin-bottom: 0.75rem; }
.quiz-card { margin-bottom: 1rem; }
.quiz-question { font-size: 1.1rem; margin-bottom: 0.5rem; }
.quiz-type-tag { margin-bottom: 1rem; }
.options { display: flex; flex-direction: column; gap: 0.5rem; }
.opt-btn { text-align: left; height: auto; padding: 0.75rem 1rem; }
.opt-group { display: flex; flex-direction: column; gap: 0.5rem; margin-bottom: 0.75rem; }
.opt-check { margin: 0; }
.fill-wrap { display: flex; flex-direction: column; gap: 0.75rem; }
.fill-input { max-width: 100%; }
.result-feedback { margin-top: 1.25rem; padding-top: 1rem; border-top: 1px solid rgba(0,0,0,0.08); }
.points-get { margin-left: 0.5rem; }
.correct-answer { margin-top: 0.5rem; color: rgba(0,0,0,0.65); font-size: 0.95rem; }
.question-explanation { margin-top: 0.75rem; padding: 0.6rem 0.75rem; background: #f0f9ff; border-radius: 6px; font-size: 0.95rem; color: #0c4a6e; line-height: 1.5; }
.explanation-label { font-weight: 600; margin-right: 0.35rem; color: #7f1d1d; }
.btn-next { margin-top: 1rem; }
.quiz-result { text-align: center; padding: 2rem; }
.quiz-result h3 { color: var(--ant-color-primary); margin-bottom: 1rem; }
.result-summary { font-size: 1.1rem; margin-bottom: 0.5rem; }
.total-score { color: rgba(0,0,0,0.65); margin-bottom: 1rem; }

.search-row { max-width: 480px; margin: 0 auto 1.5rem; }
.search-label { text-align: center; color: #7f1d1d; font-weight: 600; font-size: 1.1rem; margin-bottom: 0.75rem; }
.ask-empty { max-width: 640px; margin: 0 auto 1.25rem; padding: 1rem; border: 1px dashed #f59e0b; border-radius: 10px; color: #78350f; background: #fffbeb; line-height: 1.6; }
.qa-list { max-width: 720px; margin: 0 auto; }
.qa-item { margin-bottom: 1.25rem; }
.qa-item-header { display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.5rem; padding-left: 0.5rem; }
.mascot-mini { width: 32px; height: 32px; border-radius: 50%; object-fit: cover; border: 2px solid #7f1d1d; }
.mascot-name { color: #7f1d1d; font-weight: 600; font-size: 0.9rem; }
.qa-item-card { border-radius: 12px; border: 1px solid #e5e7eb; }
.qa-item-card :deep(.ant-card-body) { padding: 1rem; }
.user-question { display: flex; align-items: flex-start; gap: 0.5rem; margin-bottom: 0.75rem; }
.q-icon { display: inline-flex; align-items: center; justify-content: center; width: 24px; height: 24px; background: #7f1d1d; color: #fff; border-radius: 50%; font-weight: 600; font-size: 0.85rem; flex-shrink: 0; }
.q-text { color: #374151; font-size: 1rem; line-height: 1.5; }
.mascot-answer { display: flex; align-items: flex-start; gap: 0.5rem; }
.a-icon { display: inline-flex; align-items: center; justify-content: center; width: 24px; height: 24px; background: #fbbf24; color: #78350f; border-radius: 50%; font-weight: 600; font-size: 0.85rem; flex-shrink: 0; }
.a-content { flex: 1; color: rgba(0,0,0,0.85); font-size: 0.95rem; line-height: 1.6; }
.a-content :deep(p) { margin-bottom: 0.75rem; }
.a-content :deep(p:last-child) { margin-bottom: 0; }
.a-content :deep(h1), .a-content :deep(h2), .a-content :deep(h3) { color: #7f1d1d; margin-top: 0.75rem; margin-bottom: 0.5rem; }
.a-content :deep(ul), .a-content :deep(ol) { padding-left: 1.5rem; margin-bottom: 0.75rem; }
.a-content :deep(li) { margin-bottom: 0.35rem; }
.a-content :deep(strong) { color: #7f1d1d; font-weight: 600; }
.reference-list { margin-top: 1rem; padding-top: 0.75rem; border-top: 1px solid #f3f4f6; }
.reference-title { color: #7f1d1d; font-weight: 600; margin-bottom: 0.5rem; }
.reference-item { padding: 0.65rem 0.75rem; border-radius: 8px; background: #f9fafb; margin-bottom: 0.5rem; }
.reference-source { color: #374151; font-size: 0.9rem; font-weight: 600; margin-bottom: 0.35rem; }
.reference-snippet { color: #6b7280; font-size: 0.85rem; line-height: 1.5; }
.reference-alert { margin-top: 1rem; }
</style>
