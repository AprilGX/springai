/**
 * chat.js —— 与后端 Spring AI 服务通信的 API 封装
 *
 * 架构说明：
 *   浏览器 → 请求 /api/xxx → Vite 开发服务器 (5173) proxy 转发 → Spring Boot (8080)
 *   这样前后端不同端口也不会跨域，开发和生产部署都方便。
 */

const BASE = import.meta.env.VITE_DEMO1_BASE || '/api'

/**
 * 从后端获取可用的 AI 模型列表
 * 返回格式：[{ id: 'deepseek', name: 'DeepSeek V4 Flash' }, { id: 'kimi', name: 'Kimi K3' }]
 */
export async function fetchModels() {
  const res = await fetch(`${BASE}/models`)
  if (!res.ok) throw new Error(`请求失败: ${res.status}`)
  return res.json()
}

/**
 * 发送消息到指定模型
 * @param {string} message - 用户输入的消息
 * @param {string} model   - 模型 id，如 "deepseek" 或 "kimi"
 * @returns {Promise<{reply: string}>} 后端返回的 AI 回复
 */
export async function sendMessage(message, model) {
  // URL 参数编码：中文等特殊字符需要 encodeURIComponent
  const res = await fetch(`${BASE}/chat?message=${encodeURIComponent(message)}&model=${model}`)
  if (!res.ok) throw new Error(`请求失败: ${res.status}`)
  return res.json()
}
