import type {
  AskEvent,
  AuditEntry,
  SampleQuestion,
  SchemaCatalog,
} from './types'

const API = '/api'

async function getJson<T>(path: string): Promise<T> {
  const response = await fetch(`${API}${path}`)
  if (!response.ok) {
    throw new Error(`请求失败：HTTP ${response.status}`)
  }
  return (await response.json()) as T
}

export function fetchSamples(): Promise<SampleQuestion[]> {
  return getJson<SampleQuestion[]>('/samples')
}

export function fetchSchema(): Promise<SchemaCatalog> {
  return getJson<SchemaCatalog>('/schema')
}

export function fetchAudit(limit = 20): Promise<AuditEntry[]> {
  return getJson<AuditEntry[]>(`/audit?limit=${limit}`)
}

export async function askOnce(question: string) {
  const response = await fetch(`${API}/ask`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ question }),
  })
  if (!response.ok) {
    const text = await response.text()
    throw new Error(text || `请求失败：HTTP ${response.status}`)
  }
  return response.json()
}

/**
 * 用 fetch + ReadableStream 消费 SSE。
 * 相比 EventSource，这种方式支持 POST，并且可以随时 abort。
 */
export async function* streamAsk(
  question: string,
  signal?: AbortSignal,
): AsyncGenerator<AskEvent> {
  const response = await fetch(`${API}/ask/stream`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ question }),
    signal,
  })

  if (!response.ok || !response.body) {
    const text = await response.text().catch(() => '')
    throw new Error(text || `请求失败：HTTP ${response.status}`)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  while (true) {
    const { value, done } = await reader.read()
    if (done) {
      break
    }
    buffer += decoder.decode(value, { stream: true })

    let boundary = buffer.indexOf('\n\n')
    while (boundary >= 0) {
      const chunk = buffer.slice(0, boundary)
      buffer = buffer.slice(boundary + 2)

      const dataLine = chunk
        .split('\n')
        .find((line) => line.startsWith('data:'))
      if (dataLine) {
        const payload = dataLine.slice(5).trim()
        if (payload) {
          try {
            yield JSON.parse(payload) as AskEvent
          } catch {
            // SSE 分片可能还没拼完整，忽略即可，下一轮会继续拼接。
          }
        }
      }

      boundary = buffer.indexOf('\n\n')
    }
  }
}
