<script setup>
/**
 * App.vue —— 根组件，提供顶部导航，在 AI 对话和知识库两个页面之间切换。
 */
import { ref } from 'vue'
import ChatBox from './components/ChatBox.vue'
import KnowledgeBase from './components/KnowledgeBase.vue'

/** 当前页面：'ai' = AI对话, 'kb' = 知识库 */
const page = ref('kb')
</script>

<template>
  <div class="root">
    <!-- 全局导航栏 -->
    <nav class="nav">
      <span class="nav-title">Spring AI</span>
      <div class="nav-tabs">
        <button :class="{ active: page === 'ai' }" @click="page = 'ai'">AI 对话</button>
        <button :class="{ active: page === 'kb' }" @click="page = 'kb'">知识库</button>
      </div>
    </nav>

    <!-- 页面内容 -->
    <ChatBox v-if="page === 'ai'" />
    <KnowledgeBase v-if="page === 'kb'" />
  </div>
</template>

<style scoped>
.root {
  height: 100dvh;
  display: flex;
  flex-direction: column;
}

.nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  height: 44px;
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  flex-shrink: 0;
}

.nav-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--primary);
  letter-spacing: 0.5px;
}

.nav-tabs {
  display: flex;
  gap: 4px;
}

.nav-tabs button {
  padding: 5px 14px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s;
}

.nav-tabs button.active {
  background: var(--primary-light);
  color: var(--primary);
  font-weight: 500;
}

@media (max-width: 640px) {
  .nav { padding: 0 14px; }
}
</style>
