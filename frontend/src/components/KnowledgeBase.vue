<script setup>
/**
 * KnowledgeBase.vue —— 知识库管理 + RAG 对话组件。
 *
 * 两个 Tab：
 *   文档管理 — 上传、查看、删除文档，查看 ETL 处理状态
 *   知识库问答 — 基于已处理文档的 RAG 检索增强对话
 */
import { ref, nextTick, onMounted } from 'vue'
import { uploadDocument, listDocuments, deleteDocument, ragChat } from '../api/knowledge.js'

/* ==================== Tab 切换 ==================== */
const activeTab = ref('docs')  // 'docs' | 'chat'

/* ==================== 文档管理状态 ==================== */
const docs = ref([])
const uploading = ref(false)
const uploadMsg = ref('')

/* ==================== 对话状态 ==================== */
const messages = ref([])
const input = ref('')
const loading = ref(false)
const chatRef = ref(null)
const inputRef = ref(null)

/* ==================== 生命周期 ==================== */
onMounted(async () => {
  await refreshDocs()
})

/* ==================== 文档操作方法 ==================== */
async function refreshDocs() {
  try {
    docs.value = await listDocuments()
  } catch {
    docs.value = []
  }
}

async function handleUpload(e) {
  const file = e.target.files?.[0]
  if (!file) return

  uploading.value = true
  uploadMsg.value = ''
  try {
    await uploadDocument(file)
    uploadMsg.value = `"${file.name}" 上传成功，正在处理...`
    await refreshDocs()
  } catch (err) {
    uploadMsg.value = `上传失败: ${err.message}`
  } finally {
    uploading.value = false
    e.target.value = ''
  }
}

async function handleDelete(id, name) {
  if (!confirm(`确认删除 "${name}" ？`)) return
  try {
    await deleteDocument(id)
    await refreshDocs()
  } catch (err) {
    alert(`删除失败: ${err.message}`)
  }
}

/** 状态的中文映射 */
function statusLabel(status) {
  const map = {
    UPLOADED: '已上传', PARSING: '解析中', SPLITTING: '分片中',
    EMBEDDING: '向量化中', COMPLETED: '完成', FAILED: '失败'
  }
  return map[status] || status
}

function statusClass(status) {
  if (status === 'COMPLETED') return 'tag-ok'
  if (status === 'FAILED') return 'tag-fail'
  return 'tag-pending'
}

/* ==================== 对话方法 ==================== */
function scrollBottom() {
  nextTick(() => {
    if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight
  })
}

async function handleSend() {
  const text = input.value.trim()
  if (!text || loading.value) return

  messages.value.push({ role: 'user', content: text })
  input.value = ''
  loading.value = true
  scrollBottom()

  try {
    const data = await ragChat(text)
    messages.value.push({ role: 'assistant', content: data.reply })
  } catch {
    messages.value.push({ role: 'assistant', content: '请求失败，请确认知识库后端已启动', error: true })
  } finally {
    loading.value = false
    scrollBottom()
    inputRef.value?.focus()
  }
}

function handleKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    handleSend()
  }
}
</script>

<template>
  <div class="kb-shell">
    <div class="kb-container">

      <!-- ==================== 顶栏 ==================== -->
      <header class="kb-topbar">
        <div class="kb-brand">
          <div class="kb-logo">KB</div>
          <div class="kb-title">知识库</div>
        </div>
        <div class="kb-tabs">
          <button :class="{ active: activeTab === 'docs' }" @click="activeTab = 'docs'">文档管理</button>
          <button :class="{ active: activeTab === 'chat' }" @click="activeTab = 'chat'">知识库问答</button>
        </div>
      </header>

      <!-- ==================== 文档管理 Tab ==================== -->
      <main v-if="activeTab === 'docs'" class="kb-docs">
        <div class="upload-zone">
          <label class="upload-btn" :class="{ disabled: uploading }">
            {{ uploading ? '上传中...' : '+ 上传文档' }}
            <input type="file" hidden accept=".pdf,.doc,.docx,.txt,.md,.xlsx,.pptx" @change="handleUpload" :disabled="uploading" />
          </label>
          <span class="upload-hint">支持 PDF / Word / TXT / Markdown / Excel / PPT</span>
          <span v-if="uploadMsg" class="upload-msg">{{ uploadMsg }}</span>
        </div>

        <div v-if="docs.length === 0" class="empty">暂无文档，上传一个试试</div>

        <div v-for="doc in docs" :key="doc.id" class="doc-card">
          <div class="doc-info">
            <div class="doc-name">{{ doc.fileName }}</div>
            <div class="doc-meta">{{ doc.fileType }} · {{ formatSize(doc.fileSize) }}</div>
            <div v-if="doc.status === 'FAILED' && doc.errorMessage" class="doc-error">{{ doc.errorMessage }}</div>
          </div>
          <div class="doc-right">
            <span :class="['doc-status', statusClass(doc.status)]">{{ statusLabel(doc.status) }}</span>
            <span v-if="doc.chunkCount > 0" class="doc-chunks">{{ doc.chunkCount }} 个片段</span>
            <button class="doc-del" @click="handleDelete(doc.id, doc.fileName)">删除</button>
          </div>
        </div>
      </main>

      <!-- ==================== 知识库问答 Tab ==================== -->
      <main v-if="activeTab === 'chat'" class="kb-chat-area" ref="chatRef">
        <div v-if="messages.length === 0" class="welcome">
          <div class="welcome-icon">📚</div>
          <div class="welcome-text">知识库问答</div>
          <div class="welcome-hint">先上传文档，然后基于知识库内容提问</div>
        </div>

        <div v-for="(msg, i) in messages" :key="i" :class="['msg-row', msg.role]">
          <div class="msg-avatar">{{ msg.role === 'user' ? '👤' : '🤖' }}</div>
          <div class="msg-body">
            <div class="msg-content" :class="{ error: msg.error }">{{ msg.content }}</div>
          </div>
        </div>

        <div v-if="loading" class="msg-row assistant">
          <div class="msg-avatar">🤖</div>
          <div class="msg-body">
            <div class="msg-content typing">
              <span class="dot"></span><span class="dot"></span><span class="dot"></span>
            </div>
          </div>
        </div>
      </main>

      <!-- ==================== 输入区 ==================== -->
      <footer v-if="activeTab === 'chat'" class="input-area">
        <div class="input-wrapper">
          <input ref="inputRef" v-model="input" placeholder="基于知识库提问，Enter 发送..."
                 :disabled="loading" @keydown="handleKeydown" />
          <button :disabled="loading || !input.trim()" @click="handleSend">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <line x1="22" y1="2" x2="11" y2="13"></line>
              <polygon points="22 2 15 22 11 13 2 9 22 2"></polygon>
            </svg>
          </button>
        </div>
      </footer>

    </div>
  </div>
</template>

<script>
/** 格式化文件大小 */
function formatSize(bytes) {
  if (!bytes || bytes === 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(1024))
  return (bytes / Math.pow(1024, i)).toFixed(i > 0 ? 1 : 0) + ' ' + units[i]
}
</script>

<style scoped>
/* ==================== 布局 ==================== */
.kb-shell {
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background: var(--bg);
}
.kb-container {
  width: 100%;
  max-width: 720px;
  margin: 0 auto;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--surface);
  border-left: 1px solid var(--border);
  border-right: 1px solid var(--border);
}

/* ==================== 顶栏 ==================== */
.kb-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  height: 56px;
  border-bottom: 1px solid var(--border);
  flex-shrink: 0;
}
.kb-brand { display: flex; align-items: center; gap: 10px; }
.kb-logo {
  width: 30px; height: 30px; border-radius: 6px;
  background: linear-gradient(135deg, #059669, #10b981);
  color: #fff; font-size: 14px; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.kb-title { font-size: 15px; font-weight: 600; }

/* Tab 按钮 */
.kb-tabs { display: flex; gap: 4px; }
.kb-tabs button {
  padding: 6px 14px; border: 1px solid var(--border); border-radius: 8px;
  background: transparent; color: var(--text-secondary); font-size: 13px;
  cursor: pointer; transition: all 0.2s;
}
.kb-tabs button.active {
  background: var(--primary); color: #fff; border-color: var(--primary);
}

/* ==================== 文档管理 ==================== */
.kb-docs {
  flex: 1; overflow-y: auto; padding: 20px;
}
.upload-zone {
  display: flex; align-items: center; gap: 12px; margin-bottom: 20px;
  padding: 16px; background: var(--bg); border-radius: 10px;
  border: 1px dashed var(--border); flex-wrap: wrap;
}
.upload-btn {
  padding: 8px 18px; background: var(--primary); color: #fff;
  border-radius: 8px; font-size: 14px; cursor: pointer;
  transition: opacity 0.2s; white-space: nowrap;
}
.upload-btn.disabled { opacity: 0.5; cursor: not-allowed; }
.upload-hint { font-size: 12px; color: var(--text-secondary); }
.upload-msg { font-size: 12px; color: var(--primary); width: 100%; }

.empty { text-align: center; color: var(--text-secondary); margin-top: 40px; font-size: 14px; }

/* 文档卡片 */
.doc-card {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px; border: 1px solid var(--border); border-radius: 10px;
  margin-bottom: 10px; gap: 12px;
}
.doc-info { min-width: 0; flex: 1; }
.doc-name { font-size: 14px; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.doc-meta { font-size: 12px; color: var(--text-secondary); margin-top: 2px; }
.doc-error {
  font-size: 12px; color: #dc2626; margin-top: 4px;
  word-break: break-all; line-height: 1.4;
}
.doc-right { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
.doc-status { font-size: 12px; padding: 2px 8px; border-radius: 4px; }
.tag-pending { background: #fef3c7; color: #92400e; }
.tag-ok { background: #d1fae5; color: #065f46; }
.tag-fail { background: #fee2e2; color: #991b1b; }
.doc-chunks { font-size: 12px; color: var(--text-secondary); }
.doc-del {
  padding: 4px 10px; border: 1px solid #fecaca; border-radius: 6px;
  background: transparent; color: #dc2626; font-size: 12px; cursor: pointer;
}

/* ==================== 知识库问答（复用 demo1 聊天样式） ==================== */
.kb-chat-area {
  flex: 1; overflow-y: auto; padding: 20px; scroll-behavior: smooth;
}
.welcome { text-align: center; margin-top: 25vh; }
.welcome-icon { font-size: 48px; margin-bottom: 12px; }
.welcome-text { font-size: 18px; font-weight: 600; color: var(--text); margin-bottom: 6px; }
.welcome-hint { font-size: 13px; color: var(--text-secondary); }

.msg-row { display: flex; gap: 12px; margin-bottom: 20px; animation: fadeUp 0.3s ease; }
@keyframes fadeUp {
  from { opacity: 0; transform: translateY(8px); }
  to   { opacity: 1; transform: translateY(0); }
}
.msg-avatar {
  width: 32px; height: 32px; border-radius: 50%; display: flex;
  align-items: center; justify-content: center; font-size: 18px;
  flex-shrink: 0; background: var(--surface); box-shadow: var(--shadow);
}
.msg-body { max-width: 75%; min-width: 0; }
.msg-content {
  padding: 12px 16px; border-radius: 14px; line-height: 1.65;
  font-size: 14px; word-break: break-word; white-space: pre-wrap;
}
.msg-row.user .msg-body { margin-left: auto; }
.msg-row.user .msg-content { background: var(--user-bubble); color: #fff; border-bottom-right-radius: 4px; }
.msg-row.assistant .msg-content { background: var(--ai-bubble); color: var(--text); border-bottom-left-radius: 4px; }
.msg-content.error { background: #fef2f2; color: #dc2626; border: 1px solid #fecaca; }

.typing { display: flex; align-items: center; gap: 4px; padding: 14px 20px; }
.typing .dot {
  width: 7px; height: 7px; border-radius: 50%; background: #94a3b8;
  animation: bounce 1.4s ease-in-out infinite both;
}
.typing .dot:nth-child(1) { animation-delay: 0s; }
.typing .dot:nth-child(2) { animation-delay: 0.2s; }
.typing .dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

/* 输入区 */
.input-area {
  padding: 12px 20px; background: var(--surface);
  border-top: 1px solid var(--border); flex-shrink: 0;
}
.input-wrapper {
  display: flex; gap: 10px; align-items: center;
  background: var(--bg); border-radius: 12px; padding: 4px 4px 4px 16px;
  border: 1px solid var(--border); transition: border-color 0.2s, box-shadow 0.2s;
}
.input-wrapper:focus-within { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(79,70,229,0.1); }
.input-wrapper input {
  flex: 1; border: none; outline: none; background: transparent;
  font-size: 14px; color: var(--text); padding: 8px 0;
}
.input-wrapper input::placeholder { color: var(--text-secondary); }
.input-wrapper button {
  width: 38px; height: 38px; border-radius: 10px; border: none;
  background: var(--primary); color: #fff; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: opacity 0.2s, transform 0.15s; flex-shrink: 0;
}
.input-wrapper button:hover:not(:disabled) { opacity: 0.9; transform: scale(1.05); }
.input-wrapper button:disabled { opacity: 0.35; cursor: not-allowed; }

/* 响应式 */
@media (max-width: 640px) {
  .kb-container { border: none; }
  .kb-topbar { padding: 0 14px; height: 50px; }
  .kb-docs { padding: 14px; }
  .kb-chat-area { padding: 14px; }
  .msg-body { max-width: 85%; }
  .input-area { padding: 10px 14px; }
}
</style>
