<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { fetchModels, sendMessage } from '../api/chat.js'
import MarkdownRenderer from './MarkdownRenderer.vue'

const messages = ref([])
const input = ref('')
const loading = ref(false)
const chatRef = ref(null)
const inputRef = ref(null)
const models = ref([])
const selectedModel = ref('kimi')

onMounted(async () => {
  inputRef.value?.focus()
  try {
    models.value = await fetchModels()
    if (models.value.length > 0 && !models.value.find(m => m.id === selectedModel.value)) {
      selectedModel.value = models.value[0].id
    }
  } catch {
    models.value = []
  }
})

function scrollBottom() {
  nextTick(() => {
    if (chatRef.value) chatRef.value.scrollTop = chatRef.value.scrollHeight
  })
}

async function handleSend() {
  const text = input.value.trim()
  if (!text || loading.value) return

  messages.value.push({ role: 'user', content: text, model: selectedModel.value })
  input.value = ''
  loading.value = true
  scrollBottom()

  try {
    const data = await sendMessage(text, selectedModel.value)
    messages.value.push({ role: 'assistant', content: data.reply, model: selectedModel.value })
  } catch {
    messages.value.push({ role: 'assistant', content: '请求失败，请确认后端已启动', error: true, model: selectedModel.value })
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
  <div class="shell">
    <div class="container">

      <!-- 顶栏 -->
      <header class="topbar">
        <div class="topbar-left">
          <div class="topbar-dot"></div>
          <span class="topbar-title">对话</span>
        </div>
        <select v-model="selectedModel" class="model-select">
          <option v-for="m in models" :key="m.id" :value="m.id">{{ m.name }}</option>
        </select>
      </header>

      <!-- 对话区 -->
      <main class="chat-area" ref="chatRef">
        <!-- 欢迎页 -->
        <div v-if="messages.length === 0" class="welcome">
          <div class="welcome-title">Spring AI</div>
          <div class="welcome-sub">DeepSeek & Kimi 多模型对话</div>
          <div class="welcome-hint">试试问天气、查时间，AI 会自动调用工具</div>
        </div>

        <!-- 消息列表 -->
        <div v-for="(msg, i) in messages" :key="i" :class="['msg-row', msg.role]">
          <div class="msg-bubble" :class="{ error: msg.error }">
            <div class="msg-label" v-if="msg.role === 'assistant'">
              {{ models.find(m => m.id === msg.model)?.name || msg.model }}
            </div>
            <MarkdownRenderer v-if="msg.role === 'assistant'" :content="msg.content" />
            <div v-else class="msg-text">{{ msg.content }}</div>
          </div>
        </div>

        <!-- 加载动画 -->
        <div v-if="loading" class="msg-row assistant">
          <div class="msg-bubble typing">
            <span class="dot"></span><span class="dot"></span><span class="dot"></span>
          </div>
        </div>
      </main>

      <!-- 输入区 -->
      <footer class="input-area">
        <div class="input-row">
          <input
            ref="inputRef"
            v-model="input"
            placeholder="输入消息，Enter 发送…"
            :disabled="loading"
            @keydown="handleKeydown"
          />
          <button
            class="send-btn"
            :disabled="loading || !input.trim()"
            @click="handleSend"
            aria-label="发送"
          >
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
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
}

.topbar-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--primary);
}

.topbar-title {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 600;
  letter-spacing: -0.374px;
  color: var(--ink);
}

.model-select {
  padding: 5px 26px 5px 12px;
  border: 1px solid var(--hairline);
  border-radius: var(--radius-pill);
  background: var(--parchment);
  color: var(--ink);
  font-family: var(--font-text);
  font-size: 13px;
  font-weight: 400;
  cursor: pointer;
  outline: none;
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg width='10' height='6' viewBox='0 0 10 6' fill='none' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M1 1L5 5L9 1' stroke='%2386868b' stroke-width='1.5' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 8px center;
}

.model-select:focus {
  border-color: var(--primary);
}

/* 对话区 */
.chat-area {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-lg);
  scroll-behavior: smooth;
}

/* 欢迎页 */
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
  margin-bottom: 6px;
}

.welcome-sub {
  font-family: var(--font-display);
  font-size: 21px;
  font-weight: 600;
  letter-spacing: 0.231px;
  color: var(--ink);
  margin-bottom: 10px;
}

.welcome-hint {
  font-size: 14px;
  color: var(--ink-muted);
  letter-spacing: -0.224px;
}

/* 消息行 */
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

.msg-label {
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0;
  color: var(--ink-muted);
  margin-bottom: 3px;
}

/* 打字动画 */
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

@media (max-width: 640px) {
  .container {
    max-width: 100%;
  }

  .topbar {
    padding: 0 var(--space-md);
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

  .welcome-title {
    font-size: 28px;
  }

  .welcome {
    margin-top: 16vh;
  }
}

@media (max-width: 380px) {
  .msg-bubble {
    max-width: 96%;
  }
}
</style>
