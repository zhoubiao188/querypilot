import { useCallback, useEffect, useRef, useState } from 'react'
import AuditPanel from './components/AuditPanel'
import GuardPanel from './components/GuardPanel'
import ResultTable from './components/ResultTable'
import SchemaPanel from './components/SchemaPanel'
import SqlCard from './components/SqlCard'
import { fetchAudit, fetchSamples, fetchSchema, streamAsk } from './api'
import type {
  AskEvent,
  AuditEntry,
  DoneData,
  GuardResult,
  Meta,
  QueryRows,
  SampleQuestion,
  SchemaCatalog,
  SqlData,
  StepItem,
  StepStatus,
} from './types'

function App() {
  const [samples, setSamples] = useState<SampleQuestion[]>([])
  const [schema, setSchema] = useState<SchemaCatalog | null>(null)
  const [audit, setAudit] = useState<AuditEntry[]>([])

  const [question, setQuestion] = useState('最近 30 天各渠道的 GMV 和订单数')
  const [steps, setSteps] = useState<StepItem[]>([])
  const [meta, setMeta] = useState<Meta | null>(null)
  const [sqlData, setSqlData] = useState<SqlData | null>(null)
  const [guard, setGuard] = useState<GuardResult | null>(null)
  const [rows, setRows] = useState<QueryRows | null>(null)
  const [insight, setInsight] = useState('')
  const [done, setDone] = useState<DoneData | null>(null)
  const [error, setError] = useState('')
  const [requestId, setRequestId] = useState('')
  const [loading, setLoading] = useState(false)

  const abortRef = useRef<AbortController | null>(null)

  const refreshAudit = useCallback(async () => {
    try {
      setAudit(await fetchAudit(12))
    } catch {
      // 审计接口失败不阻塞主流程
    }
  }, [])

  useEffect(() => {
    fetchSamples().then(setSamples).catch(() => setSamples([]))
    fetchSchema().then(setSchema).catch(() => setSchema(null))
    refreshAudit()
  }, [refreshAudit])

  const handleEvent = (event: AskEvent) => {
    switch (event.type) {
      case 'meta':
        setMeta(event.data as Meta)
        setRequestId(event.requestId || '')
        break
      case 'step': {
        if (!event.step) {
          break
        }
        const item: StepItem = {
          id: event.step,
          title: event.title || event.step,
          status: (event.status || 'running') as StepStatus,
          detail: event.detail || '',
        }
        setSteps((previous) => {
          const index = previous.findIndex((step) => step.id === item.id)
          if (index < 0) {
            return [...previous, item]
          }
          const next = [...previous]
          next[index] = item
          return next
        })
        break
      }
      case 'sql':
        setSqlData(event.data as SqlData)
        break
      case 'guard':
        setGuard(event.data as GuardResult)
        break
      case 'rows':
        setRows(event.data as QueryRows)
        break
      case 'insight':
        setInsight((event.data as { text: string }).text)
        break
      case 'error':
        setError(event.detail || '执行失败')
        break
      case 'done':
        setDone(event.data as DoneData)
        setLoading(false)
        refreshAudit()
        break
    }
  }

  const run = async (override?: string) => {
    const text = (override ?? question).trim()
    if (!text || loading) {
      return
    }
    if (override) {
      setQuestion(override)
    }

    setLoading(true)
    setSteps([])
    setMeta(null)
    setSqlData(null)
    setGuard(null)
    setRows(null)
    setInsight('')
    setDone(null)
    setError('')
    setRequestId('')

    const controller = new AbortController()
    abortRef.current = controller
    try {
      for await (const event of streamAsk(text, controller.signal)) {
        handleEvent(event)
      }
    } catch (ex) {
      if ((ex as Error).name !== 'AbortError') {
        setError((ex as Error).message || '请求失败')
      }
    } finally {
      setLoading(false)
      abortRef.current = null
    }
  }

  const stop = () => {
    abortRef.current?.abort()
    setLoading(false)
  }

  return (
    <div className="app">
      <header className="hero">
        <div className="hero-inner">
          <div className="brand-row">
            <div className="logo">QP</div>
            <div className="brand-text">
              <h1>QueryPilot</h1>
              <p>Text-to-SQL Agent · 只读 · 可审计</p>
            </div>
            <div className="hero-badges">
              <span>Spring Boot 3</span>
              <span>Spring AI</span>
              <span>React 18</span>
            </div>
          </div>

          <p className="hero-lede">
            业务同学一句中文，Agent 生成 SQL、过 AST 门禁、跑只读库，再把结果讲清楚。
          </p>

          <div className="hero-stats">
            <div>
              <strong>5</strong>
              <span>只读表</span>
            </div>
            <div>
              <strong>200</strong>
              <span>行上限</span>
            </div>
            <div>
              <strong>3s</strong>
              <span>查询超时</span>
            </div>
            <div>
              <strong>0</strong>
              <span>写权限</span>
            </div>
          </div>
        </div>
      </header>

      <main className="layout">
        <div className="main-col">
          <section className="card ask-card">
            <div className="ask-head">
              <div>
                <span className="eyebrow">Ask in Chinese</span>
                <h2>你想查什么？</h2>
              </div>
              <span className={`badge ${meta?.mode === 'demo' ? 'warn' : 'neutral'}`}>
                {meta ? (meta.mode === 'demo' ? 'DEMO 模式' : meta.model) : 'DEMO / 真实模型均可'}
              </span>
            </div>

            <textarea
              value={question}
              onChange={(event) => setQuestion(event.target.value)}
              onKeyDown={(event) => {
                if ((event.metaKey || event.ctrlKey) && event.key === 'Enter') {
                  event.preventDefault()
                  run()
                }
              }}
              rows={3}
              maxLength={500}
              placeholder="例如：最近 30 天各渠道的 GMV 和订单数"
            />

            <div className="samples">
              {samples.map((sample) => (
                <button
                  className="chip"
                  key={sample.label}
                  onClick={() => {
                    if (!loading) {
                      run(sample.question)
                    }
                  }}
                  title={sample.question}
                >
                  {sample.label}
                </button>
              ))}
            </div>

            <div className="ask-actions">
              <div className="hint">⌘ / Ctrl + Enter 运行 · reader 只读账号 · 结果自动脱敏</div>
              {loading ? (
                <button className="stop-btn" onClick={stop}>
                  停止
                </button>
              ) : (
                <button className="run-btn" onClick={() => run()} disabled={!question.trim()}>
                  开始分析
                </button>
              )}
            </div>

            {requestId && <div className="request-id">requestId · {requestId}</div>}
          </section>

          {error && (
            <section className="card error-card">
              <div className="error-icon">!</div>
              <div>
                <strong>这次没有跑通</strong>
                <p>{error}</p>
              </div>
            </section>
          )}

          {steps.length > 0 && (
            <section className="card timeline-card">
              <div className="card-head">
                <div>
                  <span className="eyebrow">Agent Trace</span>
                  <h2>执行轨迹</h2>
                </div>
                {loading && <span className="pulse">运行中</span>}
              </div>
              <div className="timeline">
                {steps.map((step) => (
                  <div className={`timeline-item ${step.status}`} key={step.id}>
                    <div className="timeline-dot">
                      {step.status === 'done' ? '✓' : step.status === 'failed' ? '✕' : '•'}
                    </div>
                    <div className="timeline-body">
                      <div className="timeline-title">{step.title}</div>
                      <div className="timeline-detail">{step.detail}</div>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}

          {guard && <GuardPanel guard={guard} />}
          {sqlData && <SqlCard sqlData={sqlData} guard={guard} />}
          {rows && <ResultTable rows={rows} />}

          {insight && (
            <section className="card insight-card">
              <div className="card-head">
                <div>
                  <span className="eyebrow">Insight</span>
                  <h2>结果解读</h2>
                </div>
                {done && (
                  <span className={`badge ${done.success ? 'ok' : 'bad'}`}>
                    {done.success ? '完成' : done.refused ? '已拒绝' : '失败'}
                  </span>
                )}
              </div>
              <p>{insight}</p>
              {done && (
                <div className="done-stats">
                  <span>{done.attempts} 次尝试</span>
                  <span>{done.elapsedMs} ms</span>
                  <span>{done.rowCount} 行</span>
                  {done.refused && <span>只读门禁已阻止写操作</span>}
                </div>
              )}
            </section>
          )}

          {steps.length === 0 && !loading && !error && (
            <section className="card empty-card">
              <div className="empty-orbit">
                <span>NL</span>
                <i />
                <span>SQL</span>
              </div>
              <h2>用一句中文，把数据库变成可对话的报表</h2>
              <p>
                输入问题后，Agent 会读取裁剪过的 Schema、生成一条 SELECT、先过 AST 门禁，
                再交给只有 SELECT 权限的账号执行。手机号、邮箱、身份证会在结果集里自动脱敏。
              </p>
              <div className="flow">
                <span>中文问题</span>
                <i>→</i>
                <span>生成 SQL</span>
                <i>→</i>
                <span>AST 门禁</span>
                <i>→</i>
                <span>只读执行</span>
                <i>→</i>
                <span>结果解读</span>
              </div>
            </section>
          )}
        </div>

        <aside className="side-col">
          <SchemaPanel schema={schema} />
          <AuditPanel audit={audit} onRefresh={refreshAudit} />

          <section className="card side-card side-note">
            <span className="eyebrow">Boundary</span>
            <h2>这个 Demo 的边界</h2>
            <ul>
              <li>H2 内存库，只做只读查询演示，不连生产库。</li>
              <li>Demo 模式用确定性脚本，无 API Key 也能跑通全链路。</li>
              <li>真实模式只需配置 OpenAI 兼容的 AI_BASE_URL / AI_API_KEY / AI_MODEL。</li>
              <li>所有 SQL 与执行结果都写入 query_audit，便于事后复盘。</li>
            </ul>
          </section>
        </aside>
      </main>

      <footer className="footer">
        <span>QueryPilot · Spring Boot 3 + Spring AI + React 18</span>
        <span>完整源码：github.com/zhoubiao188/querypilot</span>
      </footer>
    </div>
  )
}

export default App
