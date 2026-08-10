const BASE = '/api/v1'

function getAuthHeaders() {
    const auth = sessionStorage.getItem('knowledge_auth')
    return auth ? { 'Authorization': 'Basic ' + auth } : {}
}

export function verifyAuth(username, password) {
    const auth = btoa(username + ':' + password)
    return fetch(`${BASE}/documents`, { headers: { 'Authorization': 'Basic ' + auth } })
        .then(res => {
            if (res.ok) { sessionStorage.setItem('knowledge_auth', auth); return true }
            return false
        })
}

export function isAuthenticated() {
    return !!sessionStorage.getItem('knowledge_auth')
}

export function logout() {
    sessionStorage.removeItem('knowledge_auth')
}

export async function uploadDocument(file) {
    const formData = new FormData()
    formData.append('file', file)
    const res = await fetch(`${BASE}/documents/upload`, {
        method: 'POST',
        body: formData,
        headers: getAuthHeaders()
    })
    if (!res.ok) throw new Error(`上传失败: ${res.status}`)
    return res.json()
}

export async function listDocuments() {
    const res = await fetch(`${BASE}/documents`, { headers: getAuthHeaders() })
    if (!res.ok) throw new Error(`获取列表失败: ${res.status}`)
    return res.json()
}

export async function deleteDocument(id) {
    const res = await fetch(`${BASE}/documents/${id}`, { method: 'DELETE', headers: getAuthHeaders() })
    if (!res.ok) throw new Error(`删除失败: ${res.status}`)
}

export async function ragChat(message) {
    const res = await fetch(`${BASE}/chat?message=${encodeURIComponent(message)}`)
    if (!res.ok) throw new Error(`请求失败: ${res.status}`)
    return res.json()
}

export function ragChatStream(message, onStep, onDone, onError) {
    const url = `${BASE}/chat?message=${encodeURIComponent(message)}`
    const es = new EventSource(url)

    es.addEventListener('step', (e) => {
        try { onStep(JSON.parse(e.data)) } catch (_) {}
    })

    es.addEventListener('done', (e) => {
        try { onDone(JSON.parse(e.data)) } catch (_) {}
        es.close()
    })

    es.addEventListener('error', () => {
        es.close()
        onError('请求失败或连接中断')
    })
}
