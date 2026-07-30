<script setup>
import { ref, nextTick, onMounted } from 'vue'
import {
  uploadDocument, listDocuments, deleteDocument, ragChat,
  verifyAuth, isAuthenticated, logout
} from '../api/knowledge.js'

const activeTab = ref('docs')
const docs = ref([])
const uploading = ref(false)
const uploadMsg = ref('')

const messages = ref([])
const input = ref('')
const loading = ref(false)
const chatRef = ref(null)
const inputRef = ref(null)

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
    uploadMsg.value = `"${file.name}" 上传成功，正在处理...`
    await refreshDocs()
  } catch (err) {
    uploadMsg.value = `上传失败: ${err.message}`
  } finally { uploading.value = false; e.target.value = '' }
}

async function handleDelete(id, name) {
  if (!confirm(`确认删除 "${name}" ？`)) return
  try { await deleteDocument(id); await refreshDocs() }
  catch (err) { alert(`删除失败: ${err.message}`) }
}

function statusLabel(s) {
  const m = { UPLOADED: '已上传', PARSING: '解析中', SPLITTING: '分片中', EMBEDDING: '向量化中', COMPLETED: '完成', FAILED: '失败' }
  return m[s] || s
}
function statusClass(s) {
  if (s === 'COMPLETED') return 'tag-ok'
  if (s === 'FAILED') return 'tag-fail'
  return 'tag-pending'
}

function scrollBottom() {
  nextTick(() => { if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight })
}

async function handleSend() {
  const text = input.value.trim()
  if (!text || loading.value) return
  messages.value.push({ role: 'user', content: text })
  input.value = ''; loading.value = true; scrollBottom()
  try {
    const data = await ragChat(text)
    messages.value.push({ role: 'assistant', content: data.reply })
  } catch {
    messages.value.push({ role: 'assistant', content: '请求失败', error: true })
  } finally { loading.value = false; scrollBottom(); inputRef.value?.focus() }
}

function handleKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); handleSend() }
}
</script>

<script>function formatSize(b){if(!b||b===0)return'0 B';const u=['B','KB','MB','GB'];const i=Math.floor(Math.log(b)/Math.log(1024));return(b/Math.pow(1024,i)).toFixed(i>0?1:0)+' '+u[i]}</script>

<template>
<div class="kb-shell">
  <div class="kb-container">

    <!-- 顶栏 -->
    <header class="kb-topbar">
      <div class="kb-brand"><div class="kb-logo">KB</div><div class="kb-title">知识库</div></div>
      <div class="kb-tabs">
        <button :class="{ active: activeTab === 'docs' }" @click="activeTab = 'docs'">文档管理</button>
        <button :class="{ active: activeTab === 'chat' }" @click="activeTab = 'chat'">知识库问答</button>
      </div>
      <button v-if="authenticated" class="logout-btn" @click="doLogout" title="退出登录">退出</button>
    </header>

    <!-- 登录 -->
    <main v-if="activeTab === 'docs' && !authenticated" class="login-wrap">
      <div class="login-card">
        <div class="login-icon">🔐</div>
        <div class="login-title">管理登录</div>
        <input v-model="authUser" placeholder="用户名" class="login-input" @keydown.enter="doLogin" />
        <input v-model="authPass" type="password" placeholder="密码" class="login-input" @keydown.enter="doLogin" />
        <button class="login-btn" @click="doLogin">登录</button>
        <div v-if="authError" class="login-error">{{ authError }}</div>
      </div>
    </main>

    <!-- 文档管理 -->
    <main v-if="activeTab === 'docs' && authenticated" class="kb-docs">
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
          <span v-if="doc.chunkCount > 0" class="doc-chunks">{{ doc.chunkCount }} 片段</span>
          <button class="doc-del" @click="handleDelete(doc.id, doc.fileName)">删除</button>
        </div>
      </div>
    </main>

    <!-- 知识库问答 -->
    <main v-if="activeTab === 'chat'" class="kb-chat-area" ref="chatRef">
      <div v-if="messages.length === 0" class="welcome">
        <div class="welcome-icon">📚</div><div class="welcome-text">知识库问答</div><div class="welcome-hint">先上传文档，基于知识库内容提问</div>
      </div>
      <div v-for="(msg, i) in messages" :key="i" :class="['msg-row', msg.role]">
        <div class="msg-avatar">{{ msg.role === 'user' ? '👤' : '🤖' }}</div>
        <div class="msg-body"><div class="msg-content" :class="{ error: msg.error }">{{ msg.content }}</div></div>
      </div>
      <div v-if="loading" class="msg-row assistant">
        <div class="msg-avatar">🤖</div><div class="msg-body"><div class="msg-content typing"><span class="dot"></span><span class="dot"></span><span class="dot"></span></div></div>
      </div>
    </main>

    <!-- 输入区 -->
    <footer v-if="activeTab === 'chat'" class="input-area">
      <div class="input-wrapper">
        <input ref="inputRef" v-model="input" placeholder="基于知识库提问，Enter 发送..." :disabled="loading" @keydown="handleKeydown" />
        <button :disabled="loading || !input.trim()" @click="handleSend">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
        </button>
      </div>
    </footer>

  </div>
</div>
</template>

<style scoped>
.kb-shell { height: 100dvh; display: flex; flex-direction: column; background: var(--bg); }
.kb-container { width: 100%; max-width: 720px; margin: 0 auto; height: 100%; display: flex; flex-direction: column; background: var(--surface); border-left: 1px solid var(--border); border-right: 1px solid var(--border); }

/* 顶栏 */
.kb-topbar { display: flex; align-items: center; justify-content: space-between; padding: 0 16px; height: 50px; border-bottom: 1px solid var(--border); flex-shrink: 0; gap: 8px; }
.kb-brand { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
.kb-logo { width: 28px; height: 28px; border-radius: 6px; background: linear-gradient(135deg, #059669, #10b981); color: #fff; font-size: 13px; font-weight: 700; display: flex; align-items: center; justify-content: center; }
.kb-title { font-size: 15px; font-weight: 600; white-space: nowrap; }
.kb-tabs { display: flex; gap: 2px; }
.kb-tabs button { padding: 5px 10px; border: 1px solid var(--border); border-radius: 8px; background: transparent; color: var(--text-secondary); font-size: 12px; cursor: pointer; transition: all 0.2s; white-space: nowrap; }
.kb-tabs button.active { background: var(--primary); color: #fff; border-color: var(--primary); }
.logout-btn { padding: 4px 10px; border: 1px solid #fecaca; border-radius: 6px; background: transparent; color: #dc2626; font-size: 11px; cursor: pointer; white-space: nowrap; flex-shrink: 0; }

/* 登录 */
.login-wrap { flex: 1; display: flex; align-items: center; justify-content: center; padding: 20px; }
.login-card { width: 100%; max-width: 300px; text-align: center; }
.login-icon { font-size: 40px; margin-bottom: 10px; }
.login-title { font-size: 16px; font-weight: 600; margin-bottom: 16px; }
.login-input { width: 100%; padding: 10px 14px; border: 1px solid var(--border); border-radius: 10px; font-size: 14px; outline: none; margin-bottom: 10px; box-sizing: border-box; }
.login-input:focus { border-color: var(--primary); }
.login-btn { width: 100%; padding: 10px; background: var(--primary); color: #fff; border: none; border-radius: 10px; font-size: 15px; cursor: pointer; }
.login-error { color: #dc2626; font-size: 13px; margin-top: 8px; }

/* 文档 */
.kb-docs { flex: 1; overflow-y: auto; padding: 16px; }
.upload-zone { display: flex; align-items: center; gap: 10px; margin-bottom: 16px; padding: 14px; background: var(--bg); border-radius: 10px; border: 1px dashed var(--border); flex-wrap: wrap; }
.upload-btn { padding: 8px 16px; background: var(--primary); color: #fff; border-radius: 8px; font-size: 13px; cursor: pointer; white-space: nowrap; }
.upload-btn.disabled { opacity: 0.5; cursor: not-allowed; }
.upload-hint { font-size: 11px; color: var(--text-secondary); }
.upload-msg { font-size: 12px; color: var(--primary); width: 100%; }
.empty { text-align: center; color: var(--text-secondary); margin-top: 40px; font-size: 14px; }
.doc-card { display: flex; align-items: center; justify-content: space-between; padding: 12px; border: 1px solid var(--border); border-radius: 10px; margin-bottom: 8px; gap: 10px; }
.doc-info { min-width: 0; flex: 1; }
.doc-name { font-size: 14px; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.doc-meta { font-size: 11px; color: var(--text-secondary); margin-top: 2px; }
.doc-error { font-size: 11px; color: #dc2626; margin-top: 4px; word-break: break-all; line-height: 1.4; }
.doc-right { display: flex; align-items: center; gap: 6px; flex-shrink: 0; }
.doc-status { font-size: 11px; padding: 2px 6px; border-radius: 4px; }
.tag-pending { background: #fef3c7; color: #92400e; }
.tag-ok { background: #d1fae5; color: #065f46; }
.tag-fail { background: #fee2e2; color: #991b1b; }
.doc-chunks { font-size: 11px; color: var(--text-secondary); display: none; }
.doc-del { padding: 4px 8px; border: 1px solid #fecaca; border-radius: 6px; background: transparent; color: #dc2626; font-size: 11px; cursor: pointer; white-space: nowrap; }

/* 对话 */
.kb-chat-area { flex: 1; overflow-y: auto; padding: 16px; scroll-behavior: smooth; }
.welcome { text-align: center; margin-top: 20vh; }
.welcome-icon { font-size: 44px; margin-bottom: 10px; }
.welcome-text { font-size: 17px; font-weight: 600; color: var(--text); margin-bottom: 4px; }
.welcome-hint { font-size: 13px; color: var(--text-secondary); }
.msg-row { display: flex; gap: 10px; margin-bottom: 18px; animation: fadeUp 0.3s ease; }
@keyframes fadeUp { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: translateY(0); } }
.msg-avatar { width: 30px; height: 30px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 16px; flex-shrink: 0; background: var(--surface); }
.msg-body { max-width: 75%; min-width: 0; }
.msg-content { padding: 10px 14px; border-radius: 14px; line-height: 1.6; font-size: 14px; word-break: break-word; white-space: pre-wrap; }
.msg-row.user .msg-body { margin-left: auto; }
.msg-row.user .msg-content { background: var(--user-bubble); color: #fff; border-bottom-right-radius: 4px; }
.msg-row.assistant .msg-content { background: var(--ai-bubble); color: var(--text); border-bottom-left-radius: 4px; }
.msg-content.error { background: #fef2f2; color: #dc2626; border: 1px solid #fecaca; }
.typing { display: flex; align-items: center; gap: 4px; padding: 12px 18px; }
.typing .dot { width: 7px; height: 7px; border-radius: 50%; background: #94a3b8; animation: bounce 1.4s ease-in-out infinite both; }
.typing .dot:nth-child(1) { animation-delay: 0s; } .typing .dot:nth-child(2) { animation-delay: 0.2s; } .typing .dot:nth-child(3) { animation-delay: 0.4s; }
@keyframes bounce { 0%,80%,100% { transform: scale(0.6); opacity: 0.4; } 40% { transform: scale(1); opacity: 1; } }
.input-area { padding: 10px 16px; background: var(--surface); border-top: 1px solid var(--border); flex-shrink: 0; }
.input-wrapper { display: flex; gap: 8px; align-items: center; background: var(--bg); border-radius: 12px; padding: 3px 3px 3px 14px; border: 1px solid var(--border); transition: border-color 0.2s; }
.input-wrapper:focus-within { border-color: var(--primary); }
.input-wrapper input { flex: 1; border: none; outline: none; background: transparent; font-size: 14px; color: var(--text); padding: 8px 0; }
.input-wrapper input::placeholder { color: var(--text-secondary); }
.input-wrapper button { width: 36px; height: 36px; border-radius: 10px; border: none; background: var(--primary); color: #fff; cursor: pointer; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.input-wrapper button:disabled { opacity: 0.35; cursor: not-allowed; }

/* 响应式 */
@media (min-width: 641px) {
  .doc-chunks { display: inline; }
  .kb-tabs button { font-size: 13px; padding: 6px 14px; }
}
@media (max-width: 640px) {
  .kb-container { border: none; }
  .kb-topbar { padding: 0 10px; height: 46px; }
  .kb-docs { padding: 10px; }
  .kb-chat-area { padding: 10px; }
  .msg-body { max-width: 85%; }
  .input-area { padding: 8px 10px; }
  .doc-card { flex-direction: column; align-items: stretch; }
  .doc-right { justify-content: flex-start; }
  .upload-zone { flex-direction: column; align-items: flex-start; }
  .welcome { margin-top: 15vh; }
}
@media (max-width: 380px) {
  .kb-tabs button { font-size: 11px; padding: 4px 8px; }
  .kb-title { font-size: 13px; }
  .msg-body { max-width: 90%; }
}
</style>
