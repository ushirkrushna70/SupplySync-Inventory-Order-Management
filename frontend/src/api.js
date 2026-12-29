export const session = {
  get() { try { return JSON.parse(localStorage.getItem(KEY)) } catch { return null } },
  set(v) { try { v ? localStorage.setItem(KEY, JSON.stringify(v)) : localStorage.removeItem(KEY) } catch {} }
}
const KEY = 'app-session-' + (import.meta.env.VITE_APP || 'app')

let refreshing = null
function refresh() {
  // Parallel requests share one refresh call because each token works once.
  refreshing ||= fetch('/api/auth/refresh', { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken: session.get()?.refreshToken }) })
    .then(async r => { if (!r.ok) return false; session.set(await r.json()); return true })
    .catch(() => false).finally(() => { refreshing = null })
  return refreshing
}

export function logout() {
  const t = session.get()?.refreshToken
  if (t) api('/auth/logout', 'POST', { refreshToken: t }).catch(() => {})
  session.set(null)
}

export async function api(path, method = 'GET', body, retried) {
  const s = session.get()
  const res = await fetch('/api' + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(s && { Authorization: 'Bearer ' + s.token }) },
    body: body && JSON.stringify(body)
  })
  if (res.status === 401 && !path.startsWith('/auth')) {
    if (!retried && await refresh()) return api(path, method, body, true)
    session.set(null); location.reload()
  }
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch {}
  if (!res.ok) throw new Error(data?.message || 'Something went wrong (' + res.status + ')')
  return data
}
