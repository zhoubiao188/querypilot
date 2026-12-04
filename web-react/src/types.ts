export type StepStatus = 'running' | 'done' | 'failed'

export interface AskEvent {
  type: 'meta' | 'step' | 'sql' | 'guard' | 'rows' | 'insight' | 'error' | 'done'
  requestId?: string
  step?: string
  status?: StepStatus
  title?: string
  detail?: string
  data?: any
}

export interface Meta {
  mode: string
  model: string
  maxRows: number
  maxAttempts: number
}

export interface ColumnMeta {
  name: string
  type: string
}

export interface QueryRows {
  columns: ColumnMeta[]
  rows: Record<string, unknown>[]
  rowCount: number
  truncated: boolean
  maskedColumns: string[]
  maskedCells: number
  elapsedMs: number
}

export interface GuardCheck {
  name: string
  passed: boolean
  detail: string
}

export interface GuardResult {
  allowed: boolean
  hardBlock: boolean
  sql: string
  originalSql: string
  tables: string[]
  appliedLimit: number
  checks: GuardCheck[]
  violations: string[]
}

export interface SqlData {
  attempt: number
  sql: string
  source: string
  latencyMs: number
  note: string
}

export interface DoneData {
  success: boolean
  refused: boolean
  attempts: number
  elapsedMs: number
  rowCount: number
}

export interface SampleQuestion {
  label: string
  question: string
}

export interface TableSchema {
  name: string
  rowCount: number
  columns: { name: string; type: string }[]
}

export interface SchemaCatalog {
  tables: TableSchema[]
}

export interface AuditEntry {
  id: number
  question: string
  sql: string
  allowed: boolean
  attempts: number
  rowCount: number
  elapsedMs: number
  maskedCells: number
  error: string | null
  createdAt: string
}

export interface StepItem {
  id: string
  title: string
  status: StepStatus
  detail: string
}
