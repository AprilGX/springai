<script setup>
import { ref } from 'vue'
import ChatBox from './components/ChatBox.vue'
import KnowledgeBase from './components/KnowledgeBase.vue'

const page = ref('kb')
</script>

<template>
  <div class="root">
    <!-- 全局导航栏：Apple 风格超薄 44px 黑色顶栏 -->
    <nav class="global-nav">
      <span class="nav-logo">Spring AI</span>
      <div class="nav-tabs">
        <button
          :class="{ active: page === 'ai' }"
          @click="page = 'ai'"
        >AI 对话</button>
        <button
          :class="{ active: page === 'kb' }"
          @click="page = 'kb'"
        >知识库</button>
      </div>
    </nav>

    <ChatBox v-if="page === 'ai'" />
    <KnowledgeBase v-if="page === 'kb'" />
  </div>
</template>

<style scoped>
.root {
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background: var(--parchment);
}

.global-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 22px;
  height: 44px;
  background: var(--surface-black);
  color: var(--canvas);
  flex-shrink: 0;
}

.nav-logo {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: -0.2px;
  color: var(--canvas);
}

.nav-tabs {
  display: flex;
  gap: 0;
}

.nav-tabs button {
  padding: 4px 14px;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--ink-subtle);
  font-family: var(--font-text);
  font-size: 12px;
  font-weight: 400;
  letter-spacing: -0.12px;
  cursor: pointer;
  transition: color 0.2s, background 0.2s;
}

.nav-tabs button:hover {
  color: var(--canvas);
}

.nav-tabs button.active {
  background: rgba(255, 255, 255, 0.15);
  color: var(--canvas);
  font-weight: 500;
}

@media (max-width: 640px) {
  .global-nav {
    padding: 0 14px;
  }
}
</style>
