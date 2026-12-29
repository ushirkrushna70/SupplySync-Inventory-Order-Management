import { createContext, useContext, useEffect, useState, useCallback } from 'react'
import { api } from './api'

export const inr = n => '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 })
export const date = d => new Date(d).toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })

const ToastCtx = createContext(() => {})
export const useToast = () => useContext(ToastCtx)
export function ToastProvider({ children }) {
  const [t, setT] = useState(null)
  const show = useCallback((msg, bad) => { setT({ msg, bad }); setTimeout(() => setT(null), 3500) }, [])
  return <ToastCtx.Provider value={show}>{children}{t && <div className={'toast' + (t.bad ? ' bad' : '')}>{t.msg}</div>}</ToastCtx.Provider>
}

/** Loads GET data and exposes reload(). */
export function useData(path, fallback = []) {
  const [data, setData] = useState(fallback)
  const [tick, setTick] = useState(0)
  const toast = useToast()
  useEffect(() => {
    let live = true
    api(path).then(d => live && setData(d)).catch(e => toast(e.message, true))
    return () => { live = false }
  }, [path, tick])
  return [data, () => setTick(x => x + 1)]
}

/** Form built from a field list. options = [[value, label]] renders a select. */
export function Form({ fields, submit, onSubmit, initial = {}, done }) {
  const [v, setV] = useState(initial)
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  const send = async e => {
    e.preventDefault()
    setBusy(true)
    const body = { ...v }
    fields.forEach(f => { if (f.options && !body[f.name] && f.options.length) body[f.name] = f.options[0][0] })
    try { await onSubmit(body); toast(done || 'Saved'); setV(initial) }
    catch (err) { toast(err.message, true) }
    finally { setBusy(false) }
  }
  return <form onSubmit={send} className="form">
    {fields.map(f => <label key={f.name}>{f.label}
      {f.options
        ? <select value={v[f.name] ?? ''} onChange={e => setV({ ...v, [f.name]: e.target.value })}>
            {f.options.map(([val, text]) => <option key={val} value={val}>{text}</option>)}
          </select>
        : <input type={f.type || 'text'} required={!f.optional} value={v[f.name] ?? ''} placeholder={f.hint}
            step={f.type === 'number' ? 'any' : undefined} min={f.min}
            onChange={e => setV({ ...v, [f.name]: e.target.value })} />}
    </label>)}
    <button disabled={busy}>{busy ? 'Please wait…' : submit}</button>
  </form>
}

export const Card = ({ title, children, extra, className = '' }) =>
  <section className={'card ' + className}>{title && <header><h3>{title}</h3>{extra}</header>}{children}</section>

export const Stat = ({ label, value, icon }) =>
  <div className="card stat"><span className="ico">{icon}</span><div><small>{label}</small><b>{value}</b></div></div>

export const Table = ({ head, rows, empty = 'No records yet' }) =>
  <div className="scroll"><table>
    <thead><tr>{head.map(h => <th key={h}>{h}</th>)}</tr></thead>
    <tbody>{rows.length
      ? rows.map((r, i) => <tr key={i}>{r.map((c, j) => <td key={j}>{c}</td>)}</tr>)
      : <tr><td colSpan={head.length} className="empty">{empty}</td></tr>}</tbody>
  </table></div>

export const Badge = ({ v }) => <span className={'badge ' + String(v).toLowerCase()}>{String(v).replace(/_/g, ' ')}</span>

export function Bars({ data, money }) {
  const max = Math.max(1, ...data.map(d => d[1]))
  if (!data.length) return <p className="empty">No data yet</p>
  return <div className="bars">{data.map(([label, value]) => <div key={label}>
    <span>{label}</span><div><i style={{ width: (value / max) * 100 + '%' }} /></div><em>{money ? inr(value) : value}</em>
  </div>)}</div>
}

export function csv(name, head, rows) {
  // Prefix formula characters so spreadsheets do not execute cell text.
  const cell = c => { let s = String(c ?? ''); if (/^[=+\-@]/.test(s)) s = "'" + s; return '"' + s.replace(/"/g, '""') + '"' }
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob(['\ufeff' + [head, ...rows].map(r => r.map(cell).join(',')).join('\n')], { type: 'text/csv' }))
  a.download = name
  a.click()
}

export function Shell({ brand, user, nav, page, setPage, onLogout, children, extra }) {
  const [dark, setDark] = useState(() => { try { return localStorage.getItem('dark') === '1' } catch { return false } })
  const [open, setOpen] = useState(false)
  useEffect(() => {
    document.body.classList.toggle('dark', dark)
    try { localStorage.setItem('dark', dark ? '1' : '0') } catch {}
  }, [dark])
  return <div className="shell">
    <aside className={open ? 'open' : ''}>
      <h1>{brand}</h1>
      {nav.map(([key, icon, label]) => <button key={key} className={page === key ? 'on' : ''}
        onClick={() => { setPage(key); setOpen(false) }}><span>{icon}</span>{label}</button>)}
      <button className="out" onClick={onLogout}><span>⏻</span>Logout</button>
    </aside>
    <main>
      <div className="top">
        <button className="ghost menu" onClick={() => setOpen(!open)}>☰</button>
        <div><h2>{nav.find(n => n[0] === page)?.[2]}</h2><small>Welcome, {user.name}</small></div>
        <div className="actions">{extra}<button className="ghost" onClick={() => setDark(!dark)}>{dark ? '☀' : '☾'}</button>
          <span className="avatar">{user.name[0]}</span></div>
      </div>
      <div className="page" key={page}>{children}</div>
    </main>
  </div>
}

export function AuthScreen({ brand, tagline, points, registerFields, demo, onAuth }) {
  const [reg, setReg] = useState(false)
  const [forgot, setForgot] = useState(false)
  if (forgot) return <Forgot back={() => setForgot(false)} />
  return <div className="auth">
    <div className="hero"><h1>{brand}</h1><h2>{tagline}</h2><ul>{points.map(p => <li key={p}>✓ {p}</li>)}</ul></div>
    <div className="panel"><div className="card">
      <h3>{reg ? 'Create account' : 'Sign in'}</h3>
      <Form key={String(reg)} submit={reg ? 'Register' : 'Login'} done="Welcome!"
        fields={reg ? registerFields : [{ name: 'email', label: 'Email', type: 'email' }, { name: 'password', label: 'Password', type: 'password' }]}
        onSubmit={async b => onAuth(await api(reg ? '/auth/register' : '/auth/login', 'POST', b))} />
      <a onClick={() => setReg(!reg)}>{reg ? 'Already registered? Sign in' : 'New here? Create an account'}</a>
      {!reg && <><br /><a onClick={() => setForgot(true)}>Forgot password?</a></>}
      {!reg && <p className="demo">{demo}</p>}
    </div></div>
  </div>
}

function Forgot({ back }) {
  const [email, setEmail] = useState('')
  return <div className="panel" style={{ minHeight: '100vh' }}><div className="card">
    <h3>Reset password</h3>
    {!email
      ? <Form key="a" submit="Send OTP" done="If the email exists, an OTP was sent" fields={[{ name: 'email', label: 'Email', type: 'email' }]}
          onSubmit={async b => { await api('/auth/forgot', 'POST', b); setEmail(b.email) }} />
      : <Form key="b" submit="Change password" done="Password changed, please login"
          fields={[{ name: 'otp', label: '6-digit OTP' }, { name: 'password', label: 'New password (min 8)', type: 'password' }]}
          onSubmit={async b => { await api('/auth/reset', 'POST', { ...b, email }); back() }} />}
    <a onClick={back}>← Back to login</a>
  </div></div>
}

export function Audit({ path }) {
  const [logs] = useData(path)
  return <Card title="Audit log (latest 200)"><Table head={['Time', 'User ID', 'Action', 'Status']}
    rows={logs.map(l => [date(l.createdAt), l.userId ?? '-', l.action, l.status])} /></Card>
}
