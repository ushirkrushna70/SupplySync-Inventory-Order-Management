import { useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api, session, logout } from './api'
import { ToastProvider, useToast, useData, Form, Card, Stat, Table, Badge, Bars, Shell, AuthScreen, Audit, inr, date, csv } from './ui'
import './styles.css'

const useAct = reload => {
  const toast = useToast()
  return (path, method = 'POST') => api(path, method).then(() => { toast('Done'); reload() }).catch(e => toast(e.message, true))
}
const send = (path, reload, method = 'POST') => async body => { await api(path, method, body); reload() }
const stockBadge = p => <Badge v={p.stock === 0 ? 'OUT' : p.stock <= p.reorderLevel ? 'LOW' : 'OK'} />
const opts = list => list.map(x => [x.id, x.name])

function Dashboard() {
  const [d] = useData('/dashboard', { byCategory: {}, topProducts: {}, lowStock: [] })
  return <>
    <div className="stats">
      <Stat icon="📦" label="Products" value={d.products ?? 0} /><Stat icon="🛒" label="Orders" value={d.orders ?? 0} />
      <Stat icon="💹" label="Revenue" value={inr(d.revenue)} /><Stat icon="🏷️" label="Stock value" value={inr(d.stockValue)} />
    </div>
    <div className="grid">
      <Card title="Stock by category"><Bars data={Object.entries(d.byCategory)} /></Card>
      <Card title="Top selling products"><Bars data={Object.entries(d.topProducts).sort((a, b) => b[1] - a[1]).slice(0, 5)} /></Card>
    </div>
    <Card title="⚠ Low stock alerts"><Table head={['Product', 'Stock', 'Reorder level', 'Supplier', '']} empty="All items are well stocked"
      rows={d.lowStock.map(p => [p.name, p.stock, p.reorderLevel, p.supplier, stockBadge(p)])} /></Card>
  </>
}

function Products({ canEdit }) {
  const [q, setQ] = useState('')
  const [page, setPage] = useState(0)
  const [data, reload] = useData(`/products?q=${encodeURIComponent(q)}&page=${page}`, { items: [], pages: 0, total: 0 })
  const [categories] = useData('/categories')
  const [suppliers] = useData('/suppliers')
  const [edit, setEdit] = useState(null)
  const act = useAct(reload)
  const toast = useToast()
  const fields = [{ name: 'sku', label: 'SKU' }, { name: 'name', label: 'Name' },
    { name: 'categoryId', label: 'Category', options: opts(categories) }, { name: 'supplierId', label: 'Supplier', options: opts(suppliers) },
    { name: 'price', label: 'Price (₹)', type: 'number', min: 0.01 },
    ...(edit ? [] : [{ name: 'stock', label: 'Opening stock', type: 'number', min: 0 }]),
    { name: 'reorderLevel', label: 'Reorder level', type: 'number', min: 0 }]
  const exportCsv = () => api('/products?size=500').then(d => csv('products.csv', ['SKU', 'Name', 'Category', 'Price', 'Stock'],
    d.items.map(p => [p.sku, p.name, p.category, p.price, p.stock]))).catch(e => toast(e.message, true))
  return <>
    <Card title={`Products (${data.total})`} extra={<button className="small" onClick={exportCsv}>Export CSV</button>}>
      <div className="filters"><input placeholder="Search name or SKU" value={q} onChange={e => { setQ(e.target.value); setPage(0) }} /></div>
      <Table head={['SKU', 'Name', 'Category', 'Price', 'Stock', 'Status', '']} rows={data.items.map(p =>
        [p.sku, p.name, p.category, inr(p.price), p.stock, stockBadge(p), canEdit && <>
          <button className="small" onClick={() => setEdit(p)}>Edit</button>
          <button className="small danger" onClick={() => confirm('Remove ' + p.name + '?') && act('/products/' + p.id, 'DELETE')}>✕</button></>])} />
      <div className="actions" style={{ marginTop: 14 }}>
        <button className="small" disabled={page === 0} onClick={() => setPage(page - 1)}>← Prev</button>
        <span>Page {page + 1} of {Math.max(data.pages, 1)}</span>
        <button className="small" disabled={page + 1 >= data.pages} onClick={() => setPage(page + 1)}>Next →</button>
      </div>
    </Card>
    {canEdit && <div className="grid"><Card title={edit ? 'Edit ' + edit.name : 'Add product'}
      extra={edit && <button className="small" onClick={() => setEdit(null)}>Cancel</button>}>
      <Form key={edit?.id ?? 'new'} initial={edit ? { ...edit } : {}} fields={fields} submit={edit ? 'Update' : 'Add product'}
        onSubmit={async b => { await api(edit ? '/products/' + edit.id : '/products', edit ? 'PUT' : 'POST', b); setEdit(null); reload() }} />
    </Card></div>}
  </>
}

function Orders() {
  const [orders, reload] = useData('/orders')
  const [products, reloadProducts] = useData('/products?size=500', { items: [] })
  const [customer, setCustomer] = useState('')
  const [cart, setCart] = useState([])
  const [bill, setBill] = useState(null)
  const toast = useToast()
  const act = useAct(() => { reload(); reloadProducts() })
  const total = cart.reduce((s, c) => s + c.price * c.quantity, 0)
  const place = () => api('/orders', 'POST', { customer, items: cart.map(c => ({ productId: c.id, quantity: c.quantity })) })
    .then(() => { toast('Order placed'); setCart([]); setCustomer(''); reload(); reloadProducts() }).catch(e => toast(e.message, true))
  return <>
    <div className="grid">
      <Card title="New order">
        <div className="form">
          <label>Customer<input value={customer} onChange={e => setCustomer(e.target.value)} /></label>
          <Form submit="Add to cart" done="Added" fields={[{ name: 'id', label: 'Product', options: products.items.map(p => [p.id, `${p.name} (${p.stock})`]) },
              { name: 'quantity', label: 'Quantity', type: 'number', min: 1 }]}
            onSubmit={async b => {
              const p = products.items.find(x => x.id === Number(b.id))
              const quantity = Number(b.quantity)
              if (!p || !Number.isInteger(quantity) || quantity < 1) throw new Error('Enter a valid quantity')
              setCart(c => [...c.filter(x => x.id !== p.id), { ...p, quantity }])
            }} />
        </div>
      </Card>
      <Card title="Cart">
        <Table head={['Item', 'Qty', 'Amount', '']} empty="Cart is empty" rows={cart.map(c => [c.name, c.quantity, inr(c.price * c.quantity),
          <button className="small danger" onClick={() => setCart(cart.filter(x => x.id !== c.id))}>✕</button>])} />
        <p style={{ margin: '12px 0' }}><b>Total: {inr(total)}</b></p>
        <button disabled={!cart.length || !customer.trim()} onClick={place}>Place order</button>
      </Card>
    </div>
    <Card title="Sales orders"><Table head={['#', 'Date', 'Customer', 'Total', 'Status', 'Action']} rows={orders.map(o =>
      [o.id, date(o.createdAt), o.customer, inr(o.total), <Badge v={o.status} />, <>
        <button className="small" onClick={() => setBill(o)}>Invoice</button>
        {o.status === 'PLACED' && <><button className="small" onClick={() => act(`/orders/${o.id}/status/SHIPPED`)}>Ship</button>
          <button className="small danger" onClick={() => act(`/orders/${o.id}/status/CANCELLED`)}>Cancel</button></>}
        {o.status === 'SHIPPED' && <button className="small" onClick={() => act(`/orders/${o.id}/status/DELIVERED`)}>Delivered</button>}
      </>])} /></Card>
    {bill && <Card title={`Invoice #${bill.id} — ${bill.customer}`} extra={<div className="actions">
      <button className="small" onClick={() => window.print()}>Print</button><button className="small" onClick={() => setBill(null)}>Close</button></div>}>
      <Table head={['Item', 'Qty', 'Price', 'Amount']} rows={bill.items.map(i => [i.name, i.quantity, inr(i.price), inr(i.price * i.quantity)])} />
      <h3 style={{ textAlign: 'right', marginTop: 12 }}>Total {inr(bill.total)}</h3>
    </Card>}
  </>
}

function Stock({ canEdit }) {
  const [moves, reload] = useData('/stock/movements')
  const [products, reloadProducts] = useData('/products?size=500', { items: [] })
  return <>
    {canEdit && <div className="grid"><Card title="Adjust stock"><Form submit="Apply" onSubmit={send('/stock/adjust', () => { reload(); reloadProducts() })}
      fields={[{ name: 'productId', label: 'Product', options: products.items.map(p => [p.id, `${p.name} (${p.stock})`]) },
        { name: 'change', label: 'Change (+ add, - remove)', type: 'number' }, { name: 'reason', label: 'Reason', hint: 'Damaged, recount…' }]} /></Card></div>}
    <Card title="Stock movement history"><Table head={['Date', 'Product', 'Change', 'Stock after', 'Reason']} rows={moves.map(m =>
      [date(m.createdAt), m.productName, <span className={m.change > 0 ? 'plus' : 'minus'}>{m.change > 0 && '+'}{m.change}</span>, m.stockAfter, m.reason])} /></Card>
  </>
}

function Purchases({ canEdit }) {
  const [list, reload] = useData('/purchases')
  const [products] = useData('/products?size=500', { items: [] })
  const act = useAct(reload)
  return <>
    {canEdit && <div className="grid"><Card title="New purchase order"><Form submit="Order from supplier" onSubmit={send('/purchases', reload)}
      fields={[{ name: 'productId', label: 'Product', options: opts(products.items) }, { name: 'quantity', label: 'Quantity', type: 'number', min: 1 }]} /></Card></div>}
    <Card title="Purchase orders"><Table head={['#', 'Date', 'Product', 'Supplier', 'Qty', 'Status', '']} rows={list.map(p =>
      [p.id, date(p.createdAt), p.product, p.supplier, p.quantity, <Badge v={p.status} />, canEdit && p.status === 'ORDERED' && <>
        <button className="small" onClick={() => act(`/purchases/${p.id}/receive`)}>Receive</button>
        <button className="small danger" onClick={() => act(`/purchases/${p.id}/cancel`)}>Cancel</button></>])} /></Card>
  </>
}

function Masters({ canEdit }) {
  const [categories, rc] = useData('/categories')
  const [suppliers, rs] = useData('/suppliers')
  return <>
    <Card title="Suppliers"><Table head={['Name', 'Email', 'Phone', 'City']} rows={suppliers.map(s => [s.name, s.email, s.phone, s.city])} /></Card>
    <Card title="Categories">{categories.map(c => <span key={c.id} className="badge" style={{ marginRight: 8 }}>{c.name}</span>)}</Card>
    {canEdit && <div className="grid">
      <Card title="Add supplier"><Form submit="Add" onSubmit={send('/suppliers', rs)} fields={[{ name: 'name', label: 'Name' },
        { name: 'email', label: 'Email', type: 'email', optional: true }, { name: 'phone', label: 'Phone', optional: true }, { name: 'city', label: 'City', optional: true }]} /></Card>
      <Card title="Add category"><Form submit="Add" onSubmit={send('/categories', rc)} fields={[{ name: 'name', label: 'Name' }]} /></Card>
    </div>}
  </>
}

function Alerts() {
  const [alerts, reload] = useData('/notifications')
  return <Card title="Order events (Kafka)" extra={<button className="small" onClick={reload}>Refresh</button>}>
    <Table head={['Received', 'Order', 'Customer', 'Status', 'Total']} empty="No events. This page needs the Docker setup (gateway + Kafka)."
      rows={alerts.map(a => { const e = JSON.parse(a.message); return [date(a.receivedAt), e.orderId, e.customer, <Badge v={e.status} />, inr(e.total)] })} />
  </Card>
}

function Users() {
  const [users, reload] = useData('/users')
  const act = useAct(reload)
  return <Card title="Users and roles"><Table head={['Name', 'Email', 'Role', 'Status', '']} rows={users.map(u => [u.name, u.email,
    <select value={u.role} onChange={e => act(`/users/${u.id}/role/${e.target.value}`)}>{['ADMIN', 'MANAGER', 'STAFF'].map(r => <option key={r}>{r}</option>)}</select>,
    <Badge v={u.enabled ? 'ACTIVE' : 'DISABLED'} />, <button className="small" onClick={() => act(`/users/${u.id}/toggle`)}>{u.enabled ? 'Disable' : 'Enable'}</button>])} /></Card>
}

function App() {
  const [s, setS] = useState(session.get())
  const [page, setPage] = useState('dashboard')
  const login = v => { session.set(v); setS(v); setPage('dashboard') }
  if (!s) return <AuthScreen brand="📦 SupplySync" tagline="Inventory and orders, always in sync." onAuth={login}
    points={['Live stock with low-stock alerts', 'Sales orders and invoices', 'Purchase orders from suppliers', 'Role based access']}
    demo="Demo: admin@supplysync.com / Admin@123 • manager@supplysync.com / Manager@123 • staff@supplysync.com / Staff@123"
    registerFields={[{ name: 'name', label: 'Full name' }, { name: 'email', label: 'Email', type: 'email' }, { name: 'password', label: 'Password (min 8)', type: 'password' }]} />
  const admin = s.user.role === 'ADMIN', canEdit = s.user.role !== 'STAFF'
  const nav = [['dashboard', '📊', 'Dashboard'], ['products', '📦', 'Products'], ['orders', '🛒', 'Orders'], ['stock', '🔄', 'Stock'],
    ['purchases', '🚚', 'Purchases'], ['masters', '🏭', 'Suppliers'], ['alerts', '🔔', 'Order alerts'],
    ...(admin ? [['users', '👥', 'Users'], ['audit', '🕵', 'Audit log']] : [])]
  const pages = { dashboard: <Dashboard />, products: <Products canEdit={canEdit} />, orders: <Orders />, stock: <Stock canEdit={canEdit} />,
    purchases: <Purchases canEdit={canEdit} />, masters: <Masters canEdit={canEdit} />, users: <Users />, alerts: <Alerts />, audit: <Audit path="/users/audit" /> }
  return <Shell brand="📦 SupplySync" user={s.user} nav={nav} page={page} setPage={setPage}
    onLogout={() => { logout(); setS(null) }}>{pages[page]}</Shell>
}

createRoot(document.getElementById('root')).render(<ToastProvider><App /></ToastProvider>)
