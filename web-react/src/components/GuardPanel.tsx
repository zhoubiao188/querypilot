import type { GuardResult } from '../types'

export default function GuardPanel({ guard }: { guard: GuardResult }) {
  return (
    <section className={`card guard-card ${guard.allowed ? 'guard-ok' : 'guard-bad'}`}>
      <div className="card-head">
        <div>
          <span className="eyebrow">Security Gate</span>
          <h2>AST 安全门禁</h2>
        </div>
        <span className={`badge ${guard.allowed ? 'ok' : 'bad'}`}>
          {guard.allowed ? '通过 · 只读' : '已拦截'}
        </span>
      </div>

      <div className="guard-grid">
        {guard.checks.map((check) => (
          <div className={`guard-item ${check.passed ? 'pass' : 'fail'}`} key={check.name}>
            <span className="guard-icon">{check.passed ? '✓' : '✕'}</span>
            <div>
              <strong>{check.name}</strong>
              <small>{check.detail}</small>
            </div>
          </div>
        ))}
      </div>

      {guard.allowed ? (
        <div className="guard-note">
          SQL 已通过 AST 校验，将以仅有 SELECT 权限的 reader 账号执行；结果集会再做一次 PII 脱敏。
        </div>
      ) : (
        <div className="alert bad">{guard.violations.join('；')}</div>
      )}
    </section>
  )
}
