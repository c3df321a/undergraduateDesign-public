const BASE_URL = 'http://localhost:8080'

/**
 * 流式 AI 对话 —— 返回 token 迭代器
 * 用法: for await (const token of chatWithQwenStream(data)) { ... }
 */
export async function* chatWithQwenStream(data) {
  const token = localStorage.getItem('token')
  const response = await fetch(`${BASE_URL}/ai/chat`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { 'token': token } : {})
    },
    body: JSON.stringify(data)
  })

  if (!response.ok) {
    throw new Error(`请求失败: ${response.status}`)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    if (done) break

    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split('\n')
    buffer = lines.pop() || ''  // 最后一段可能不完整

    for (const line of lines) {
      if (!line.startsWith('data:')) continue
      const payload = line.slice(5).trim()
      if (!payload) continue

      if (payload === '[DONE]') return       // 流结束
      if (payload.startsWith('[ERROR]')) {
        throw new Error(payload.slice(7).trim())
      }
      yield payload  // 单个 token
    }
  }
}

/**
 * 兼容旧版同步调用（内部仍走流式，返回拼接后的完整结果）
 */
export async function chatWithQwen(data) {
  let full = ''
  for await (const token of chatWithQwenStream(data)) {
    full += token
  }
  return {
    data: {
      code: 1,
      data: { llmAnswer: full }
    }
  }
}
