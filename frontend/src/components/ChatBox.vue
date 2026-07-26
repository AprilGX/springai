<script setup>
/**
 * ChatBox.vue —— 对话主组件
 * 
 * 数据流向：
 *   1. 选择模型 → selectedModel（下拉框 v-model 双向绑定）
 *   2. 用户输入 → input（输入框 v-model）
 *   3. 点击发送 → handleSend() → API 请求 → 后端 ChatService → AI 回复
 *   4. 回复追加到 messages 数组 → 模板 v-for 渲染到页面上
 * 
 * Vue 3 组合式 API 核心概念：
 *   - ref()     创建响应式数据，模板中自动追踪变化并重新渲染
 *   - onMounted() 组件挂载后执行（类似 jQuery 的 $(document).ready）
 *   - nextTick()  等 DOM 更新完成后再执行（例如滚动到底部）
 */

import { ref, nextTick, onMounted } from 'vue'
import { fetchModels, sendMessage } from '../api/chat.js'

// ==================== 响应式状态 ====================

/** 对话消息列表，每项包含 { role: 'user'|'assistant', content, model, error? } */
const messages = ref([])

/** 输入框当前内容 */
const input = ref('')

/** 是否正在等待 AI 回复（显示加载动画、禁用输入） */
const loading = ref(false)

/** 对话区域的 DOM 引用，用于自动滚动 */
const chatRef = ref(null)

/** 输入框的 DOM 引用，用于自动聚焦 */
const inputRef = ref(null)

/** 后端返回的可用模型列表 [{ id, name }] */
const models = ref([])

/** 当前选中的模型 id，默认 'kimi' */
const selectedModel = ref('kimi')

// ==================== 生命周期 ====================

/**
 * 组件挂载后：
 * 1. 自动聚焦输入框，用户可以直接打字
 * 2. 从后端拉取模型列表，展示在下拉框中
 */
onMounted(async () => {
  inputRef.value?.focus()
  try {
    models.value = await fetchModels()
    // 如果当前选中的模型不在列表中（比如后端改了配置），回退到第一个
    if (models.value.length > 0 && !models.value.find(m => m.id === selectedModel.value)) {
      selectedModel.value = models.value[0].id
    }
  } catch {
    models.value = []
  }
})

// ==================== 工具方法 ====================

/** 自动滚动对话框到底部（新消息出现时） */
function scrollBottom() {
  nextTick(() => {
    if (chatRef.value) {
      chatRef.value.scrollTop = chatRef.value.scrollHeight
    }
  })
}

// ==================== 事件处理 ====================

/**
 * 发送消息的主逻辑：
 * 1. 将用户消息推入 messages 数组 → 页面立即显示用户气泡
 * 2. 调后端 API，把模型 id 和消息内容传过去
 * 3. 将 AI 回复推入 messages 数组 → 页面显示 AI 气泡
 * 4. 如果请求失败，显示红色错误提示
 */
async function handleSend() {
  const text = input.value.trim()
  if (!text || loading.value) return

  // 添加用户消息到对话框
  messages.value.push({ role: 'user', content: text, model: selectedModel.value })
  input.value = ''        // 清空输入框
  loading.value = true     // 显示"思考中..."加载动画
  scrollBottom()

  try {
    // 发送请求到后端，带上当前选中的模型 id
    const data = await sendMessage(text, selectedModel.value)
    // 添加 AI 回复到对话框
    messages.value.push({ role: 'assistant', content: data.reply, model: selectedModel.value })
  } catch {
    // 网络错误或后端宕机时显示红色错误提示
    messages.value.push({ role: 'assistant', content: '请求失败，请确认后端已启动', error: true, model: selectedModel.value })
  } finally {
    loading.value = false
    scrollBottom()
    inputRef.value?.focus()  // 回复完成后自动聚焦输入框
  }
}

/**
 * 键盘事件处理：
 *   - Enter 键发送消息
 *   - Shift+Enter 换行（不发送）
 */
function handleKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()  // 阻止默认换行行为
    handleSend()
  }
}
</script>

<template>
  <!-- 
      布局结构（从上到下）：
        .app-shell  - 全屏容器，灰色背景
          .app-container - 最大宽度 720px，居中，白色背景
            header.topbar   - 顶栏：Logo + 模型选择器
            main.chat-area  - 对话区：消息列表 + 欢迎页 + 加载动画
            footer.input-area - 输入区：输入框 + 发送按钮
  -->
  <div class="app-shell">
    <div class="app-container">

    <!-- ==================== 顶栏 ==================== -->
    <header class="topbar">
      <!-- 左侧品牌标识 -->
      <div class="topbar-brand">
        <div class="logo">AI</div>
        <div class="topbar-title">Spring AI 对话</div>
      </div>

      <!-- 右侧模型选择下拉框 -->
      <!-- v-model="selectedModel" 实现双向绑定：选哪个，selectedModel 就变成哪个 -->
      <div class="model-selector">
        <select v-model="selectedModel">
          <!-- v-for 循环渲染每个可选模型 -->
          <option v-for="m in models" :key="m.id" :value="m.id">{{ m.name }}</option>
        </select>
      </div>
    </header>

    <!-- ==================== 对话区域 ==================== -->
    <main class="chat-area" ref="chatRef">

      <!-- 初始欢迎页：仅在没有任何消息时显示 -->
      <!-- v-if 条件渲染：messages.length === 0 时才渲染这个 div -->
      <div v-if="messages.length === 0" class="welcome">
        <div class="welcome-icon">✨</div>
        <div class="welcome-text">Spring AI + DeepSeek / Kimi</div>
        <div class="welcome-hint">试试问天气、查时间，AI 会自动调用工具</div>
      </div>

      <!-- 
        消息列表渲染：
          v-for 遍历 messages 数组，每项生成一个消息气泡
          :key  给每个节点唯一标识，Vue 用于高效 diff 更新
          :class 动态 class 绑定：根据 msg.role 切换样式
      -->
      <div v-for="(msg, i) in messages" :key="i" :class="['msg-row', msg.role]">
        <!-- 头像：用户用 👤，AI 用 🤖 -->
        <div class="msg-avatar">{{ msg.role === 'user' ? '👤' : '🤖' }}</div>
        <div class="msg-body">
          <!-- AI 回复上方显示当前使用的模型名称（用户消息不显示） -->
          <div class="msg-model-tag" v-if="msg.role === 'assistant'">
            {{ models.find(m => m.id === msg.model)?.name || msg.model }}
          </div>
          <!-- 消息内容气泡：error 存在时显示红色 -->
          <div class="msg-content" :class="{ error: msg.error }">{{ msg.content }}</div>
        </div>
      </div>

      <!-- 加载中的占位气泡（loading 为 true 时显示，带跳动圆点动画） -->
      <div v-if="loading" class="msg-row assistant">
        <div class="msg-avatar">🤖</div>
        <div class="msg-body">
          <div class="msg-content typing">
            <span class="dot"></span><span class="dot"></span><span class="dot"></span>
          </div>
        </div>
      </div>
    </main>

    <!-- ==================== 输入区域 ==================== -->
    <footer class="input-area">
      <div class="input-wrapper">
        <!-- 
          v-model.trim  双向绑定 + 自动去首尾空格
          :disabled     请求中时禁用输入
          @keydown      Enter 发送 / Shift+Enter 换行
          placeholder   输入框占位提示文本
          ref="inputRef" 用于自动聚焦
        -->
        <input
          ref="inputRef"
          v-model="input"
          placeholder="输入消息，Enter 发送..."
          :disabled="loading"
          @keydown="handleKeydown"
        />
        <!-- 发送按钮：loading 或输入为空时禁用 -->
        <button :disabled="loading || !input.trim()" @click="handleSend">
          <!-- 纸飞机 SVG 图标 -->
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

<style scoped>
/**
 * scoped 样式：这些 CSS 只作用于当前组件，不会影响其他组件
 * CSS 变量（如 var(--primary)）定义在 src/style.css 的 :root 中
 */

/* ==================== 布局 ==================== */

.app-shell {
  height: 100dvh;           /* 100dvh：移动端浏览器地址栏收起后的真实全屏高度 */
  display: flex;
  flex-direction: column;    /* 子元素从上到下排列 */
  background: var(--bg);     /* 灰色背景 #f0f2f5 */
}

.app-container {
  width: 100%;
  max-width: 720px;          /* 大屏幕上限制最大宽度，视觉聚焦 */
  margin: 0 auto;            /* 水平居中 */
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--surface); /* 白色背景 #ffffff */
  border-left: 1px solid var(--border);
  border-right: 1px solid var(--border);
}

/* ==================== 顶栏 ==================== */

.topbar {
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  padding: 0 20px;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;  /* Logo 靠左，模型选择器靠右 */
  flex-shrink: 0;                  /* 不会被压缩 */
}

/* 品牌区域：紫色小方块 + 标题 */
.topbar-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);  /* 紫色渐变 */
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.topbar-title {
  font-size: 15px;
  font-weight: 600;
}

/* ==================== 模型选择器 ==================== */

.model-selector select {
  padding: 6px 28px 6px 10px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--bg);
  color: var(--text);
  font-size: 13px;
  cursor: pointer;
  outline: none;
  appearance: none;           /* 去掉浏览器默认下拉箭头 */
  /* 自定义下拉箭头（内联 SVG） */
  background-image: url("data:image/svg+xml,%3Csvg width='10' height='6' viewBox='0 0 10 6' fill='none' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M1 1L5 5L9 1' stroke='%2394a3b8' stroke-width='1.5' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 8px center;
  transition: border-color 0.2s;
}

.model-selector select:focus {
  border-color: var(--primary);  /* 聚焦时边框变紫色 */
}

/* ==================== 对话区 ==================== */

.chat-area {
  flex: 1;                    /* 占据剩余空间 */
  overflow-y: auto;           /* 消息过多时出现滚动条 */
  padding: 20px;
  scroll-behavior: smooth;    /* 平滑滚动 */
}

/* ==================== 欢迎页 ==================== */

.welcome {
  text-align: center;
  margin-top: 25vh;           /* 垂直方向居中偏上 */
}

.welcome-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.welcome-text {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 6px;
}

.welcome-hint {
  font-size: 13px;
  color: var(--text-secondary);
}

/* ==================== 消息气泡 ==================== */

.msg-row {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  animation: fadeUp 0.3s ease;  /* 新消息淡入上滑动画 */
}

@keyframes fadeUp {
  from { opacity: 0; transform: translateY(8px); }
  to   { opacity: 1; transform: translateY(0); }
}

.msg-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;          /* 圆形头像 */
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
  background: var(--surface);
  box-shadow: var(--shadow);
}

.msg-body {
  max-width: 75%;              /* 气泡最大宽度不超过容器的 75% */
  min-width: 0;                /* 防止 flex 子元素溢出 */
}

/* AI 回复上方的小标签，显示模型名称 */
.msg-model-tag {
  font-size: 11px;
  color: var(--primary);
  margin-bottom: 2px;
  padding-left: 4px;
}

/* 消息气泡通用样式 */
.msg-content {
  padding: 12px 16px;
  border-radius: 14px;
  line-height: 1.65;
  font-size: 14px;
  word-break: break-word;      /* 长单词/URL 自动换行 */
  white-space: pre-wrap;       /* 保留空格和换行，同时自动折行 */
}

/* 用户气泡：靠右 + 紫色背景白字 */
.msg-row.user .msg-body { margin-left: auto; }
.msg-row.user .msg-content {
  background: var(--user-bubble);  /* 紫色 #4f46e5 */
  color: #fff;
  border-bottom-right-radius: 4px;  /* 小尾巴效果 */
}

/* AI 气泡：靠左 + 浅灰背景 */
.msg-row.assistant .msg-content {
  background: var(--ai-bubble);    /* 浅灰 #f1f5f9 */
  color: var(--text);
  border-bottom-left-radius: 4px;
}

/* 错误气泡：红色背景 */
.msg-content.error {
  background: #fef2f2;
  color: #dc2626;
  border: 1px solid #fecaca;
}

/* ==================== 打字动画 ==================== */

.typing {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 14px 20px;
}

/* 三个跳动的小圆点 */
.typing .dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #94a3b8;
  animation: bounce 1.4s ease-in-out infinite both;
}

/* 三个点错开动画延迟，形成波浪效果 */
.typing .dot:nth-child(1) { animation-delay: 0s; }
.typing .dot:nth-child(2) { animation-delay: 0.2s; }
.typing .dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40%            { transform: scale(1);   opacity: 1; }
}

/* ==================== 输入区 ==================== */

.input-area {
  padding: 12px 20px;
  background: var(--surface);
  border-top: 1px solid var(--border);
  flex-shrink: 0;
}

/* 输入框 + 发送按钮的容器 */
.input-wrapper {
  display: flex;
  gap: 10px;
  align-items: center;
  background: var(--bg);
  border-radius: 12px;
  padding: 4px 4px 4px 16px;
  border: 1px solid var(--border);
  transition: border-color 0.2s, box-shadow 0.2s;
}

/* 聚焦时显示紫色边框 + 外发光 */
.input-wrapper:focus-within {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.1);
}

.input-wrapper input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--text);
  padding: 8px 0;
}

.input-wrapper input::placeholder {
  color: var(--text-secondary);
}

/* 发送按钮：紫色圆角方块 */
.input-wrapper button {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  border: none;
  background: var(--primary);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: opacity 0.2s, transform 0.15s;
  flex-shrink: 0;
}

/* 悬停微动画 */
.input-wrapper button:hover:not(:disabled) {
  opacity: 0.9;
  transform: scale(1.05);
}

.input-wrapper button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

/* ==================== 响应式（手机端） ==================== */
/* @media 媒体查询：屏幕宽度 ≤ 640px 时生效 */

@media (max-width: 640px) {
  .app-container {
    border-left: none;
    border-right: none;
  }

  .topbar {
    padding: 0 14px;
    height: 50px;
  }

  .logo {
    width: 28px;
    height: 28px;
    font-size: 13px;
    border-radius: 6px;
  }

  .topbar-title {
    font-size: 14px;
  }

  .chat-area {
    padding: 14px;
  }

  .msg-body {
    max-width: 85%;    /* 手机上气泡稍宽一些 */
  }

  .input-area {
    padding: 10px 14px;
  }

  .welcome {
    margin-top: 20vh;
  }
}
</style>
