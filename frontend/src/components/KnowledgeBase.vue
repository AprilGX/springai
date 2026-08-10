<script setup>
import { ref, nextTick, onMounted } from 'vue'
import {
  uploadDocument, listDocuments, deleteDocument, ragChatStream,
  verifyAuth, isAuthenticated, logout
} from '../api/knowledge.js'
import MarkdownRenderer from './MarkdownRenderer.vue'

const activeTab = ref('docs')
const docs = ref([])
const uploading = ref(false)
const uploadMsg = ref('')

const messages = ref([])
const input = ref('')
const loading = ref(false)
const chatRef = ref(null)
const inputRef = ref(null)
const steps = ref([])

const authenticated = ref(isAuthenticated())
const authUser = ref('')
const authPass = ref('')
const authError = ref('')

async function doLogin() {
  authError.value = ''
  const ok = await verifyAuth(authUser.value, authPass.value)
  if (ok) {
    authenticated.value = true
    await refreshDocs()
  } else {
    authError.value = '用户名或密码错误'
  }
}

function doLogout() {
  logout()
  authenticated.value = false
  docs.value = []
}

onMounted(async () => {
  if (authenticated.value) await refreshDocs()
})

async function refreshDocs() {
  try { docs.value = await listDocuments() } catch { docs.value = [] }
}

async function handleUpload(e) {
  const file = e.target.files?.[0]
  if (!file) return
  uploading.value = true; uploadMsg.value = ''
  try {
    await uploadDocument(file)
    uploadMsg.value = `"${file.name}" 上传成功，正在处理…`
    await refreshDocs()
  } catch (err) {
    uploadMsg.value = `上传失败：${err.message}`
  } finally { uploading.value = false; e.target.value = '' }
}

async function handleDelete(id, name) {
  if (!confirm(`确认删除「${name}」？`)) return
  try { await deleteDocument(id); await refreshDocs() }
  catch (err) { alert(`删除失败：${err.message}`) }
}

function statusLabel(s) {
  const m = { UPLOADED: '已上传', PARSING: '解析中', SPLITTING: '分片中', EMBEDDING: '向量化中', COMPLETED: '已完成', FAILED: '失败' }
  return m[s] || s
}
function statusVariant(s) {
  if (s === 'COMPLETED') return 'success'
  if (s === 'FAILED') return 'error'
  return ''
}

function formatSize(b) {
  if (!b || b === 0) return '0 B'
  const u = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(b) / Math.log(1024))
  return (b / Math.pow(1024, i)).toFixed(i > 0 ? 1 : 0) + ' ' + u[i]
}

function scrollBottom() {
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

async function handleSend() {
  const text = input.value.trim()
  if (!text || loading.value) return
  messages.value.push({ role: 'user', content: text })
  input.value = ''; loading.value = true; steps.value = []; scrollBottom()
  try {
    await ragChatStream(text,
      (step) => { steps.value.push(step); scrollBottom() },
      (done) => { messages.value.push({ role: 'assistant', content: done.reply }); loading.value = false; steps.value = []; scrollBottom(); inputRef.value?.focus() },
      (err) => { messages.value.push({ role: 'assistant', content: err, error: true }); loading.value = false; steps.value = []; scrollBottom(); inputRef.value?.focus() }
    )
  } catch (e) {
    messages.value.push({ role: 'assistant', content: '请求失败', error: true })
    loading.value = false; steps.value = []; scrollBottom(); inputRef.value?.focus()
  }
}

function handleKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); handleSend() }
}
</script>

<template>
  <div class="shell">
    <div class="container">

      <!-- 顶栏 -->
      <header class="topbar">
        <div class="topbar-left">
          <div class="topbar-dot"></div>
          <span class="topbar-title">知识库</span>
        </div>
        <div class="tabs">
          <button :class="{ active: activeTab === 'docs' }" @click="activeTab = 'docs'">文档</button>
          <button :class="{ active: activeTab === 'chat' }" @click="activeTab = 'chat'">问答</button>
        </div>
        <button v-if="authenticated" class="logout-link" @click="doLogout">退出</button>
      </header>

      <!-- 登录 -->
      <main v-if="activeTab === 'docs' && !authenticated" class="login-wrap">
        <div class="login-card">
          <div class="login-title">登录管理</div>
          <div class="login-sub">请输入管理员账号</div>
          <input v-model="authUser" placeholder="用户名" class="login-input" @keydown.enter="doLogin" autocomplete="username" />
          <input v-model="authPass" type="password" placeholder="密码" class="login-input" @keydown.enter="doLogin" autocomplete="current-password" />
          <button class="login-btn" @click="doLogin">登录</button>
          <div v-if="authError" class="login-error">{{ authError }}</div>
        </div>
      </main>

      <!-- 文档管理 -->
      <main v-if="activeTab === 'docs' && authenticated" class="docs">
        <div class="upload-zone">
          <label class="upload-btn" :class="{ disabled: uploading }">
            {{ uploading ? '上传中…' : '+ 上传文档' }}
            <input type="file" hidden accept=".pdf,.doc,.docx,.txt,.md,.xlsx,.pptx" @change="handleUpload" :disabled="uploading" />
          </label>
          <span class="upload-hint">PDF / Word / TXT / Markdown / Excel / PPT</span>
          <span v-if="uploadMsg" class="upload-msg">{{ uploadMsg }}</span>
        </div>

        <div v-if="docs.length === 0" class="empty">暂无文档，上传一个试试</div>

        <div v-for="doc in docs" :key="doc.id" class="doc-card">
          <div class="doc-body">
            <div class="doc-name">{{ doc.fileName }}</div>
            <div class="doc-meta">{{ doc.fileType }} &middot; {{ formatSize(doc.fileSize) }}</div>
            <div v-if="doc.status === 'FAILED' && doc.errorMessage" class="doc-err">{{ doc.errorMessage }}</div>
          </div>
          <div class="doc-actions">
            <span v-if="doc.chunkCount > 0" class="doc-chunks">{{ doc.chunkCount }} 片段</span>
            <span :class="['status-chip', statusVariant(doc.status)]">{{ statusLabel(doc.status) }}</span>
            <button class="doc-del" @click="handleDelete(doc.id, doc.fileName)">删除</button>
          </div>
        </div>
      </main>

      <!-- 知识库问答 -->
      <main v-if="activeTab === 'chat'" class="chat-area" ref="chatRef">
        <div v-if="messages.length === 0" class="welcome">
          <div class="welcome-title">知识库问答</div>
          <div class="welcome-hint">基于已上传文档的内容进行提问</div>
        </div>

        <div v-for="(msg, i) in messages" :key="i" :class="['msg-row', msg.role]">
          <div class="msg-bubble" :class="{ error: msg.error }">
            <div v-if="msg.role === 'user'" class="msg-text">{{ msg.content }}</div>
            <MarkdownRenderer v-else :content="msg.content" />
          </div>
        </div>

        <div v-if="loading" class="msg-row assistant">
          <div class="msg-bubble steps-bubble">
            <div v-for="(s, i) in steps" :key="i" class="step-line" :style="{ animationDelay: '0s' }">
              <span class="step-dot"></span>
              <span class="step-text">{{ s.message }}</span>
            </div>
            <div v-if="steps.length === 0" class="typing">
              <span class="dot"></span><span class="dot"></span><span class="dot"></span>
            </div>
          </div>
        </div>
      </main>

      <!-- 输入区（仅问答 Tab） -->
      <footer v-if="activeTab === 'chat'" class="input-area">
        <div class="input-row">
          <input ref="inputRef" v-model="input" placeholder="基于知识库提问，Enter 发送…" :disabled="loading" @keydown="handleKeydown" />
          <button class="send-btn" :disabled="loading || !input.trim()" @click="handleSend" aria-label="发送">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
              <line x1="22" y1="2" x2="11" y2="13"></line>
              <polygon points="22 2 15 22 11 13 2 9 22 2"></polygon>
            </svg>
          </button>
        </div>
      </footer>

    </div>
  </div>
</template>

<style scoped>
.shell {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.container {
  width: 100%;
  max-width: 860px;
  margin: 0 auto;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--canvas);
}

/* 顶栏 */
.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-lg);
  height: 48px;
  border-bottom: 1px solid var(--divider);
  flex-shrink: 0;
  background: var(--canvas);
  gap: var(--space-sm);
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  flex-shrink: 0;
}

.topbar-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--success);
}

.topbar-title {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 600;
  letter-spacing: -0.374px;
  color: var(--ink);
}

/* 标签切换 */
.tabs {
  display: flex;
  gap: 2px;
}

.tabs button {
  padding: 5px 14px;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--ink-muted);
  font-family: var(--font-text);
  font-size: 13px;
  font-weight: 400;
  letter-spacing: -0.224px;
  cursor: pointer;
  transition: all 0.2s;
}

.tabs button:hover {
  color: var(--ink);
}

.tabs button.active {
  background: rgba(0, 102, 204, 0.1);
  color: var(--primary);
  font-weight: 500;
}

.logout-link {
  padding: 5px 12px;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--error);
  font-family: var(--font-text);
  font-size: 13px;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.15s;
}

.logout-link:hover {
  background: rgba(255, 59, 48, 0.08);
}

/* 登录 */
.login-wrap {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-lg);
}

.login-card {
  width: 100%;
  max-width: 320px;
  text-align: center;
}

.login-title {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 600;
  letter-spacing: -0.28px;
  color: var(--ink);
  margin-bottom: 4px;
}

.login-sub {
  font-size: 14px;
  color: var(--ink-muted);
  letter-spacing: -0.224px;
  margin-bottom: var(--space-lg);
}

.login-input {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid var(--hairline);
  border-radius: var(--radius-md);
  font-family: var(--font-text);
  font-size: 17px;
  font-weight: 400;
  letter-spacing: -0.374px;
  color: var(--ink);
  outline: none;
  margin-bottom: var(--space-sm);
  transition: border-color 0.2s;
}

.login-input:focus {
  border-color: var(--primary);
}

.login-btn {
  width: 100%;
  padding: 11px 22px;
  border: none;
  border-radius: var(--radius-pill);
  background: var(--primary);
  color: #fff;
  font-family: var(--font-text);
  font-size: 17px;
  font-weight: 400;
  letter-spacing: -0.374px;
  cursor: pointer;
  margin-top: var(--space-xs);
  transition: background 0.2s, transform 0.15s;
}

.login-btn:hover {
  background: var(--primary-hover);
}

.login-btn:active {
  transform: scale(0.97);
}

.login-error {
  color: var(--error);
  font-size: 14px;
  margin-top: var(--space-sm);
}

/* 文档区 */
.docs {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-lg);
}

.upload-zone {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  margin-bottom: var(--space-lg);
  padding: var(--space-md);
  background: var(--parchment);
  border-radius: var(--radius-lg);
  flex-wrap: wrap;
}

.upload-btn {
  padding: 8px 20px;
  border: none;
  border-radius: var(--radius-pill);
  background: var(--primary);
  color: #fff;
  font-family: var(--font-text);
  font-size: 14px;
  font-weight: 400;
  letter-spacing: -0.224px;
  cursor: pointer;
  white-space: nowrap;
  transition: background 0.2s;
}

.upload-btn:hover {
  background: var(--primary-hover);
}

.upload-btn.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.upload-hint {
  font-size: 13px;
  color: var(--ink-muted);
  letter-spacing: -0.12px;
}

.upload-msg {
  font-size: 13px;
  color: var(--primary);
  width: 100%;
  margin-top: var(--space-xs);
}

.empty {
  text-align: center;
  color: var(--ink-muted);
  margin-top: 60px;
  font-size: 15px;
}

.doc-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-md);
  border: 1px solid var(--divider);
  border-radius: var(--radius-lg);
  margin-bottom: var(--space-sm);
  gap: var(--space-sm);
  transition: border-color 0.15s;
}

.doc-card:hover {
  border-color: var(--hairline);
}

.doc-body {
  min-width: 0;
  flex: 1;
}

.doc-name {
  font-family: var(--font-text);
  font-size: 15px;
  font-weight: 500;
  letter-spacing: -0.224px;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.doc-meta {
  font-size: 12px;
  color: var(--ink-muted);
  letter-spacing: -0.12px;
  margin-top: 2px;
}

.doc-err {
  font-size: 12px;
  color: var(--error);
  margin-top: 4px;
  word-break: break-all;
  line-height: 1.4;
}

.doc-actions {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  flex-shrink: 0;
}

.doc-chunks {
  font-size: 12px;
  color: var(--ink-muted);
  letter-spacing: -0.12px;
}

.status-chip {
  font-size: 11px;
  font-weight: 500;
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  background: rgba(0, 102, 204, 0.08);
  color: var(--primary);
  white-space: nowrap;
}

.status-chip.success {
  background: rgba(52, 199, 89, 0.12);
  color: var(--success);
}

.status-chip.error {
  background: rgba(255, 59, 48, 0.1);
  color: var(--error);
}

.doc-del {
  padding: 5px 12px;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--error);
  font-size: 12px;
  cursor: pointer;
  white-space: nowrap;
  transition: background 0.15s;
}

.doc-del:hover {
  background: rgba(255, 59, 48, 0.08);
}

/* 问答区 */
.chat-area {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-lg);
  scroll-behavior: smooth;
}

.welcome {
  text-align: center;
  margin-top: 22vh;
}

.welcome-title {
  font-family: var(--font-display);
  font-size: 34px;
  font-weight: 600;
  letter-spacing: -0.374px;
  color: var(--ink);
  margin-bottom: 8px;
}

.welcome-hint {
  font-size: 14px;
  color: var(--ink-muted);
  letter-spacing: -0.224px;
}

.msg-row {
  display: flex;
  margin-bottom: 18px;
  animation: fadeUp 0.3s ease;
}

@keyframes fadeUp {
  from { opacity: 0; transform: translateY(6px); }
  to   { opacity: 1; transform: translateY(0); }
}

.msg-row.user {
  justify-content: flex-end;
}

.msg-bubble {
  max-width: 88%;
  padding: 10px 16px;
  border-radius: var(--radius-lg);
  font-family: var(--font-text);
  font-size: 17px;
  font-weight: 400;
  line-height: 1.47;
  letter-spacing: -0.374px;
  word-break: break-word;
  white-space: pre-wrap;
}

.msg-row.user .msg-bubble {
  background: var(--primary);
  color: #fff;
}

.msg-row.assistant .msg-bubble {
  background: var(--parchment);
  color: var(--ink);
}

.msg-bubble.error {
  background: rgba(255, 59, 48, 0.08);
  color: var(--error);
}

.typing {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 14px 20px;
}

.typing .dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--ink-muted);
  animation: bounce 1.4s ease-in-out infinite both;
}

.typing .dot:nth-child(1) { animation-delay: 0s; }
.typing .dot:nth-child(2) { animation-delay: 0.2s; }
.typing .dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40%            { transform: scale(1);   opacity: 1; }
}

.steps-bubble {
  padding: 12px 18px;
  font-size: 15px;
  min-width: 220px;
}

.step-line {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 0;
  animation: fadeIn 0.25s ease;
  color: var(--ink-muted);
}

.step-line:last-child {
  color: var(--ink);
  font-weight: 500;
}

.step-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--primary);
  flex-shrink: 0;
  animation: pulse 1.5s ease-in-out infinite;
}

.step-text { line-height: 1.4; }

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(4px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes pulse {
  0%, 100% { opacity: 0.4; transform: scale(0.8); }
  50% { opacity: 1; transform: scale(1); }
}

/* 输入区 */
.input-area {
  padding: var(--space-sm) var(--space-lg);
  background: var(--canvas);
  border-top: 1px solid var(--divider);
  flex-shrink: 0;
}

.input-row {
  display: flex;
  gap: var(--space-sm);
  align-items: center;
  background: var(--parchment);
  border-radius: var(--radius-pill);
  padding: 3px 3px 3px 20px;
  border: 1px solid transparent;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.input-row:focus-within {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(0, 102, 204, 0.12);
}

.input-row input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-family: var(--font-text);
  font-size: 17px;
  font-weight: 400;
  letter-spacing: -0.374px;
  color: var(--ink);
  padding: 8px 0;
  min-width: 0;
}

.input-row input::placeholder {
  color: var(--ink-muted);
}

.send-btn {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  border: none;
  background: var(--primary);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: background 0.2s, transform 0.15s;
}

.send-btn:hover:not(:disabled) {
  background: var(--primary-hover);
}

.send-btn:active:not(:disabled) {
  transform: scale(0.95);
}

.send-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

/* 响应式 */
@media (min-width: 641px) {
  .doc-chunks { display: inline; }
}

@media (max-width: 640px) {
  .container {
    max-width: 100%;
  }

  .topbar {
    padding: 0 var(--space-md);
    height: 46px;
  }

  .docs {
    padding: var(--space-md);
  }

  .chat-area {
    padding: var(--space-md);
  }

  .msg-bubble {
    max-width: 93%;
  }

  .input-area {
    padding: 10px var(--space-md);
  }

  .doc-card {
    flex-direction: column;
    align-items: stretch;
  }

  .doc-actions {
    justify-content: flex-start;
    flex-wrap: wrap;
  }

  .upload-zone {
    flex-direction: column;
    align-items: flex-start;
  }

  .welcome-title {
    font-size: 28px;
  }

  .welcome {
    margin-top: 16vh;
  }
}

@media (max-width: 380px) {
  .topbar-title {
    font-size: 15px;
  }

  .msg-bubble {
    max-width: 96%;
  }
}
</style>
