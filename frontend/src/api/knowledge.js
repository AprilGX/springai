/**
 * knowledge.js —— 知识库模块 API 封装。
 *
 * 所有请求以 /api/v1 为前缀，Vite 代理转发至 knowledge-base 模块（端口 8081）。
 */

const BASE = '/api/v1'

/* ---- 文档管理 ---- */

/**
 * 上传文档文件。
 * 使用 FormData 格式发送 multipart 请求，后端通过 @RequestParam("file") 接收。
 * @param {File} file 文件对象
 * @returns {Promise<Object>} 创建后的文档元信息
 */
export async function uploadDocument(file) {
  const formData = new FormData()
  formData.append('file', file)
  const res = await fetch(`${BASE}/documents/upload`, {
    method: 'POST',
    body: formData,
  })
  if (!res.ok) throw new Error(`上传失败: ${res.status}`)
  return res.json()
}

/**
 * 获取所有已上传文档的列表。
 * @returns {Promise<Array>}
 */
export async function listDocuments() {
  const res = await fetch(`${BASE}/documents`)
  if (!res.ok) throw new Error(`获取列表失败: ${res.status}`)
  return res.json()
}

/**
 * 删除指定文档（同时删除源文件）。
 * @param {string} id 文档 ID
 */
export async function deleteDocument(id) {
  const res = await fetch(`${BASE}/documents/${id}`, { method: 'DELETE' })
  if (!res.ok) throw new Error(`删除失败: ${res.status}`)
}

/* ---- 知识库问答 ---- */

/**
 * 基于知识库的 RAG 对话。
 * @param {string} message 用户问题
 * @returns {Promise<{reply: string}>}
 */
export async function ragChat(message) {
  const res = await fetch(`${BASE}/chat?message=${encodeURIComponent(message)}`)
  if (!res.ok) throw new Error(`请求失败: ${res.status}`)
  return res.json()
}
