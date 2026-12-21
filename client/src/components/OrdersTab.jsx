import { useEffect, useMemo, useState } from 'react'
import {
  Send,
  Search,
  Ban,
  Eye,
  RefreshCw,
  Copy,
  Check,
  PackageCheck,
  AlertTriangle,
  Truck,
  User,
  Clock,
  Plus,
  KeyRound,
  CheckCircle2,
  Activity,
  XCircle,
  Package
} from 'lucide-react'
import { bankApi, orderApi, productApi } from '../api'
import { CUSTOMER_TYPES, STATES } from '../constants'
import { formatDateTime, formatEnum } from '../utils/format'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label, Select } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow, TableSkeleton } from './ui/Table'
import { Drawer } from './ui/Drawer'
import { ConfirmDialog } from './ui/ConfirmDialog'
import { Pagination } from './ui/Pagination'
import { EmptyState } from './ui/EmptyState'
import { JsonInspector } from './ui/JsonInspector'
import { StatCard } from './ui/StatCard'

function statusVariant(status) {
  switch (status) {
    case 'DELIVERED':
    case 'DISPATCHED':
      return 'success'
    case 'IN_TRANSIT':
    case 'ASSIGNED':
    case 'PENDING':
      return 'warning'
    case 'FAILED':
    case 'CANCELLED':
      return 'destructive'
    default:
      return 'secondary'
  }
}

const STATUS_FILTERS = ['ALL', 'DISPATCHED', 'IN_TRANSIT', 'DELIVERED', 'FAILED', 'CANCELLED']

export default function OrdersTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 10 })
  const [pageSize, setPageSize] = useState(10)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [lookupId, setLookupId] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [searchQuery, setSearchQuery] = useState('')
  const [detailOrder, setDetailOrder] = useState(null)
  const [cancelTarget, setCancelTarget] = useState(null)
  const [cancelling, setCancelling] = useState(false)
  const [copiedTracking, setCopiedTracking] = useState(false)
  const [fieldErrors, setFieldErrors] = useState({})

  const [apiKey, setApiKey] = useState(() => sessionStorage.getItem('pd_bank_api_key') || '')
  const [banks, setBanks] = useState([])
  const [products, setProducts] = useState([])

  const [form, setForm] = useState({
    bankOrderRef: '',
    bankId: '',
    productId: '',
    customerType: CUSTOMER_TYPES[0],
    destinationState: STATES[0],
    recipientName: '',
    recipientPhone: '',
    deliveryAddress: '',
    pincode: ''
  })

  const updateApiKey = (val) => {
    setApiKey(val)
    if (val) {
      sessionStorage.setItem('pd_bank_api_key', val)
    } else {
      sessionStorage.removeItem('pd_bank_api_key')
    }
  }

  const loadOrders = async (pageNo = 0, size = pageSize) => {
    setLoading(true)
    try {
      const data = await orderApi.list(pageNo, size)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadOrders(0, pageSize)
    Promise.all([bankApi.list(0, 100), productApi.list(0, 100)])
      .then(([bankData, productData]) => {
        const bankItems = bankData?.items || []
        const productItems = productData?.items || []
        setBanks(bankItems)
        setProducts(productItems)
        setForm((prev) => ({
          ...prev,
          bankId: prev.bankId || (bankItems[0]?.bankId ? String(bankItems[0].bankId) : ''),
          productId: prev.productId || (productItems[0]?.productId ? String(productItems[0].productId) : '')
        }))
      })
      .catch(() => {})
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    setFieldErrors({})
    try {
      const res = await orderApi.create(
        {
          ...form,
          bankId: Number(form.bankId),
          productId: Number(form.productId)
        },
        apiKey.trim() || undefined
      )
      notify('success', res.message || 'Dispatch order processed')
      setCreateOpen(false)
      setDetailOrder(res.resource)
      setForm((prev) => ({
        ...prev,
        bankOrderRef: '',
        recipientName: '',
        recipientPhone: '',
        deliveryAddress: '',
        pincode: ''
      }))
      loadOrders(0, pageSize)
    } catch (err) {
      if (err.fieldErrors) setFieldErrors(err.fieldErrors)
      notify('error', err.message)
    } finally {
      setSubmitting(false)
    }
  }

  const handleLookup = async (e) => {
    e.preventDefault()
    if (!lookupId) return
    try {
      const res = await orderApi.getById(lookupId, apiKey.trim() || undefined)
      setDetailOrder(res.resource)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const confirmCancel = async () => {
    if (!cancelTarget) return
    setCancelling(true)
    try {
      const res = await orderApi.cancel(cancelTarget.orderId)
      setDetailOrder(res.resource)
      notify('success', res.message || 'Order cancelled')
      setCancelTarget(null)
      loadOrders(page.currentPage, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setCancelling(false)
    }
  }

  const copyTracking = async (text) => {
    await navigator.clipboard.writeText(text)
    setCopiedTracking(true)
    setTimeout(() => setCopiedTracking(false), 1800)
  }

  const items = page.items || []

  const stats = useMemo(() => {
    const deliveredOrDispatched = items.filter((o) => o.status === 'DELIVERED' || o.status === 'DISPATCHED').length
    const inProgress = items.filter((o) => o.status === 'IN_TRANSIT' || o.status === 'ASSIGNED' || o.status === 'PENDING').length
    const failedOrCancelled = items.filter((o) => o.status === 'FAILED' || o.status === 'CANCELLED').length
    return { deliveredOrDispatched, inProgress, failedOrCancelled }
  }, [items])

  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    return items.filter((o) => {
      if (statusFilter !== 'ALL' && o.status !== statusFilter) return false
      if (!q) return true
      return (
        String(o.orderId).includes(q) ||
        (o.bankOrderRef || '').toLowerCase().includes(q) ||
        (o.bankCode || '').toLowerCase().includes(q) ||
        (o.recipientName || '').toLowerCase().includes(q) ||
        (o.trackingId || '').toLowerCase().includes(q) ||
        (o.dispatcherName || '').toLowerCase().includes(q)
      )
    })
  }, [items, statusFilter, searchQuery])

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard
          label="Total Orders"
          value={page.totalItems ?? 0}
          hint={`Showing ${items.length} on current page`}
          icon={Package}
        />
        <StatCard
          label="Dispatched / Delivered"
          value={stats.deliveredOrDispatched}
          hint="On current page"
          icon={CheckCircle2}
          tone="success"
        />
        <StatCard
          label="In Transit / Assigned"
          value={stats.inProgress}
          hint="Active fulfillment"
          icon={Activity}
          tone="warning"
        />
        <StatCard
          label="Failed / Cancelled"
          value={stats.failedOrCancelled}
          hint="Stock restored on cancel"
          icon={XCircle}
          tone="danger"
        />
      </div>

      <Card>
        <CardHeader className="space-y-4">
          <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
            <div>
              <CardTitle>Order Ledger</CardTitle>
              <CardDescription>
                Monitor routed shipments, inspect delivery timelines, or dispatch a new bank order.
              </CardDescription>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <form onSubmit={handleLookup} className="flex items-center gap-1.5">
                <Input
                  type="number"
                  min="1"
                  placeholder="Lookup ID"
                  value={lookupId}
                  onChange={(e) => setLookupId(e.target.value)}
                  className="w-28 h-8 text-xs"
                />
                <Button type="submit" variant="outline" size="sm" title="Requires Bank X-API-Key for ownership check">
                  <Search className="h-3.5 w-3.5" />
                  Lookup
                </Button>
              </form>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => loadOrders(page.currentPage, pageSize)}
              >
                <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
                Refresh
              </Button>
              <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
                <Plus className="h-3.5 w-3.5" />
                New Dispatch Order
              </Button>
            </div>
          </div>

          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 pt-1">
            <div className="flex flex-wrap items-center gap-1.5">
              {STATUS_FILTERS.map((st) => (
                <button
                  key={st}
                  type="button"
                  onClick={() => setStatusFilter(st)}
                  className={`rounded-lg px-2.5 py-1 text-xs font-medium transition-colors cursor-pointer ${
                    statusFilter === st
                      ? 'bg-slate-900 text-white'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200/80 hover:text-slate-900'
                  }`}
                >
                  {st === 'ALL' ? 'All' : formatEnum(st)}
                </button>
              ))}
            </div>
            <div className="relative w-full sm:w-64">
              <Search className="h-3.5 w-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <Input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Filter ref, recipient, tracking..."
                className="h-8 pl-8 text-xs"
              />
            </div>
          </div>
        </CardHeader>

        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Order</TableHead>
                <TableHead>Bank & Product</TableHead>
                <TableHead>Recipient</TableHead>
                <TableHead>Routing</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Tracking ID</TableHead>
                <TableHead>Created</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableSkeleton rows={5} cols={8} />
              ) : filteredItems.length ? (
                filteredItems.map((o) => {
                  const isTerminal = o.status === 'CANCELLED' || o.status === 'DELIVERED'
                  return (
                    <TableRow key={o.orderId}>
                      <TableCell>
                        <div className="font-mono text-xs font-semibold text-slate-900">#{o.orderId}</div>
                        <div className="text-xs font-mono text-slate-500">{o.bankOrderRef}</div>
                      </TableCell>
                      <TableCell>
                        <div className="text-xs font-semibold text-slate-900">{o.bankCode}</div>
                        <div className="text-xs font-mono text-slate-500">{o.productCode}</div>
                      </TableCell>
                      <TableCell>
                        <div className="text-xs font-medium text-slate-900">{o.recipientName}</div>
                        <div className="text-[11px] text-slate-500">
                          {formatEnum(o.destinationState)} · <span className="font-mono">{o.pincode}</span>
                        </div>
                      </TableCell>
                      <TableCell>
                        <div className="text-xs font-medium text-slate-900">{o.dispatcherName || 'Unassigned'}</div>
                        <div className="text-[11px] text-slate-500">
                          {formatEnum(o.serviceType)} · {formatEnum(o.customerType)}
                        </div>
                      </TableCell>
                      <TableCell>
                        <div className="flex items-center gap-1.5">
                          <Badge variant={statusVariant(o.status)} dot>{formatEnum(o.status)}</Badge>
                          {o.retryCount > 0 && (
                            <Badge variant="outline" className="text-[10px]">R{o.retryCount}</Badge>
                          )}
                        </div>
                      </TableCell>
                      <TableCell className="font-mono text-xs text-slate-600">{o.trackingId || '—'}</TableCell>
                      <TableCell className="text-xs text-slate-500 whitespace-nowrap">
                        {formatDateTime(o.createdAt)}
                      </TableCell>
                      <TableCell className="text-right">
                        <div className="inline-flex items-center gap-1">
                          <Button
                            variant="outline"
                            size="xs"
                            onClick={() => setDetailOrder(o)}
                          >
                            <Eye className="h-3 w-3" />
                            Inspect
                          </Button>
                          <Button
                            variant="ghost"
                            size="xs"
                            disabled={isTerminal}
                            className="text-rose-600 hover:bg-rose-50 hover:text-rose-700"
                            onClick={() => setCancelTarget(o)}
                          >
                            <Ban className="h-3 w-3" />
                            Cancel
                          </Button>
                        </div>
                      </TableCell>
                    </TableRow>
                  )
                })
              ) : (
                <TableRow className="hover:bg-transparent">
                  <TableCell colSpan={8} className="p-0">
                    <EmptyState
                      icon={PackageCheck}
                      title={items.length ? 'No matching orders' : 'No dispatch orders yet'}
                      description={
                        items.length
                          ? 'Try clearing your status filter or search query.'
                          : 'Click "New Dispatch Order" to route your first shipment.'
                      }
                    />
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>

          <Pagination
            currentPage={page.currentPage}
            totalPages={page.totalPages}
            totalItems={page.totalItems}
            pageSize={pageSize}
            itemLabel="orders"
            onPageChange={(p) => loadOrders(p, pageSize)}
            onPageSizeChange={(size) => {
              setPageSize(size)
              loadOrders(0, size)
            }}
          />
        </CardContent>
      </Card>

      <Drawer
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="New Dispatch Order"
        description="Routes via rule engine or scoring, deducts inventory stock, and dispatches to the courier partner."
        width="max-w-xl"
      >
        <form id="create-order-form" onSubmit={handleCreate} className="space-y-4">
          <div className="rounded-lg border border-amber-200/80 bg-amber-50/70 p-3.5 space-y-2">
            <div className="flex items-center gap-2 text-xs font-semibold text-amber-900">
              <KeyRound className="h-3.5 w-3.5 text-amber-700" />
              Bank API Key Authentication
            </div>
            <p className="text-[11px] text-amber-800 leading-relaxed">
              Order creation requires an <code className="font-mono font-semibold">X-API-Key</code> belonging to the selected bank. Generate one under <strong>Banks &amp; API Keys</strong> if needed.
            </p>
            <Input
              required
              value={apiKey}
              onChange={(e) => updateApiKey(e.target.value)}
              placeholder="HDFC_xxxxxxxx..."
              className="font-mono text-xs bg-white"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
            <div className="sm:col-span-2">
              <Label>Bank Order Reference</Label>
              <Input
                required
                value={form.bankOrderRef}
                onChange={(e) => setForm({ ...form, bankOrderRef: e.target.value })}
                placeholder="HDFC-ORD-1001"
                className="font-mono"
              />
              {fieldErrors.bankOrderRef && <p className="mt-1 text-[11px] text-rose-600">{fieldErrors.bankOrderRef}</p>}
            </div>

            <div>
              <Label>Bank</Label>
              {banks.length > 0 ? (
                <Select
                  required
                  value={form.bankId}
                  onChange={(e) => setForm({ ...form, bankId: e.target.value })}
                >
                  {banks.map((b) => (
                    <option key={b.bankId} value={b.bankId}>
                      {b.bankCode} · {b.bankName} (#{b.bankId})
                    </option>
                  ))}
                </Select>
              ) : (
                <Input
                  type="number"
                  min="1"
                  required
                  value={form.bankId}
                  onChange={(e) => setForm({ ...form, bankId: e.target.value })}
                  placeholder="1"
                />
              )}
              {fieldErrors.bankId && <p className="mt-1 text-[11px] text-rose-600">{fieldErrors.bankId}</p>}
            </div>

            <div>
              <Label>Product</Label>
              {products.length > 0 ? (
                <Select
                  required
                  value={form.productId}
                  onChange={(e) => setForm({ ...form, productId: e.target.value })}
                >
                  {products.map((p) => (
                    <option key={p.productId} value={p.productId}>
                      {p.productCode} · {p.name} ({p.stockQuantity} in stock)
                    </option>
                  ))}
                </Select>
              ) : (
                <Input
                  type="number"
                  min="1"
                  required
                  value={form.productId}
                  onChange={(e) => setForm({ ...form, productId: e.target.value })}
                  placeholder="1"
                />
              )}
              {fieldErrors.productId && <p className="mt-1 text-[11px] text-rose-600">{fieldErrors.productId}</p>}
            </div>

            <div>
              <Label>Customer Type</Label>
              <Select value={form.customerType} onChange={(e) => setForm({ ...form, customerType: e.target.value })}>
                {CUSTOMER_TYPES.map((ct) => <option key={ct} value={ct}>{formatEnum(ct)}</option>)}
              </Select>
            </div>

            <div>
              <Label>Destination State</Label>
              <Select value={form.destinationState} onChange={(e) => setForm({ ...form, destinationState: e.target.value })}>
                {STATES.map((st) => <option key={st} value={st}>{formatEnum(st)}</option>)}
              </Select>
            </div>
          </div>

          <div className="border-t border-slate-100 pt-4 space-y-3.5">
            <div className="text-xs font-semibold text-slate-900">Recipient &amp; Delivery Address</div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
              <div>
                <Label>Recipient Name</Label>
                <Input
                  required
                  value={form.recipientName}
                  onChange={(e) => setForm({ ...form, recipientName: e.target.value })}
                  placeholder="Aarav Sharma"
                />
                {fieldErrors.recipientName && <p className="mt-1 text-[11px] text-rose-600">{fieldErrors.recipientName}</p>}
              </div>
              <div>
                <Label>Recipient Phone</Label>
                <Input
                  required
                  value={form.recipientPhone}
                  onChange={(e) => setForm({ ...form, recipientPhone: e.target.value })}
                  placeholder="9876543210"
                />
                {fieldErrors.recipientPhone && <p className="mt-1 text-[11px] text-rose-600">{fieldErrors.recipientPhone}</p>}
              </div>
              <div className="sm:col-span-2 grid grid-cols-3 gap-3">
                <div className="col-span-2">
                  <Label>Delivery Address</Label>
                  <Input
                    required
                    value={form.deliveryAddress}
                    onChange={(e) => setForm({ ...form, deliveryAddress: e.target.value })}
                    placeholder="12 MG Road, Indiranagar"
                  />
                  {fieldErrors.deliveryAddress && <p className="mt-1 text-[11px] text-rose-600">{fieldErrors.deliveryAddress}</p>}
                </div>
                <div>
                  <Label>Pincode</Label>
                  <Input
                    required
                    maxLength={10}
                    value={form.pincode}
                    onChange={(e) => setForm({ ...form, pincode: e.target.value })}
                    placeholder="560001"
                    className="font-mono"
                  />
                  {fieldErrors.pincode && <p className="mt-1 text-[11px] text-rose-600">{fieldErrors.pincode}</p>}
                </div>
              </div>
            </div>
          </div>

          <div className="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)} disabled={submitting}>
              Cancel
            </Button>
            <Button type="submit" disabled={submitting}>
              <Send className="h-3.5 w-3.5" />
              {submitting ? 'Dispatching...' : 'Create & Dispatch'}
            </Button>
          </div>
        </form>
      </Drawer>

      <Drawer
        open={Boolean(detailOrder)}
        onClose={() => setDetailOrder(null)}
        title={`Order #${detailOrder?.orderId}`}
        description={detailOrder?.bankOrderRef ? `Bank Ref: ${detailOrder.bankOrderRef}` : undefined}
        width="max-w-xl"
        footer={
          detailOrder && (
            <div className="flex items-center justify-between">
              <Button variant="outline" size="sm" onClick={() => setDetailOrder(null)}>
                Close
              </Button>
              {detailOrder.status !== 'CANCELLED' && detailOrder.status !== 'DELIVERED' && (
                <Button
                  variant="destructive"
                  size="sm"
                  onClick={() => setCancelTarget(detailOrder)}
                >
                  <Ban className="h-3.5 w-3.5" />
                  Cancel Order
                </Button>
              )}
            </div>
          )
        }
      >
        {detailOrder && (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-slate-200 bg-slate-50/80 p-3.5">
              <div className="flex items-center gap-2">
                <Badge variant={statusVariant(detailOrder.status)} dot className="text-xs px-2.5 py-1">
                  {formatEnum(detailOrder.status)}
                </Badge>
                {detailOrder.retryCount > 0 && (
                  <Badge variant="outline">Retries: {detailOrder.retryCount}</Badge>
                )}
              </div>
              {detailOrder.trackingId && (
                <button
                  type="button"
                  onClick={() => copyTracking(detailOrder.trackingId)}
                  className="inline-flex items-center gap-1.5 rounded-md border border-slate-200 bg-white px-2.5 py-1 text-xs font-mono text-slate-700 hover:bg-slate-50 cursor-pointer"
                >
                  <span>{detailOrder.trackingId}</span>
                  {copiedTracking ? <Check className="h-3 w-3 text-emerald-600" /> : <Copy className="h-3 w-3 text-slate-400" />}
                </button>
              )}
            </div>

            {detailOrder.failureReason && (
              <div className="flex items-start gap-2.5 rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-800">
                <AlertTriangle className="h-4 w-4 shrink-0 mt-0.5 text-rose-600" />
                <div>
                  <div className="font-semibold">Failure Reason</div>
                  <div className="mt-0.5">{detailOrder.failureReason}</div>
                </div>
              </div>
            )}

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
              <div className="rounded-lg border border-slate-200/80 p-3.5 space-y-2">
                <div className="flex items-center gap-1.5 font-semibold text-slate-900">
                  <Truck className="h-3.5 w-3.5 text-slate-400" />
                  Routing &amp; Item
                </div>
                <dl className="space-y-1.5 text-slate-600">
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Bank</dt>
                    <dd className="font-medium text-slate-900">{detailOrder.bankCode} (#{detailOrder.bankId})</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Product</dt>
                    <dd className="font-mono text-slate-900">{detailOrder.productCode} (#{detailOrder.productId})</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Dispatcher</dt>
                    <dd className="font-medium text-slate-900">{detailOrder.dispatcherName || 'Unassigned'}</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Service</dt>
                    <dd>{formatEnum(detailOrder.serviceType)}</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Customer</dt>
                    <dd>{formatEnum(detailOrder.customerType)}</dd>
                  </div>
                </dl>
              </div>

              <div className="rounded-lg border border-slate-200/80 p-3.5 space-y-2">
                <div className="flex items-center gap-1.5 font-semibold text-slate-900">
                  <User className="h-3.5 w-3.5 text-slate-400" />
                  Recipient &amp; Destination
                </div>
                <dl className="space-y-1.5 text-slate-600">
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Name</dt>
                    <dd className="font-medium text-slate-900">{detailOrder.recipientName}</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Phone</dt>
                    <dd className="font-mono text-slate-900">{detailOrder.recipientPhone}</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">State</dt>
                    <dd>{formatEnum(detailOrder.destinationState)}</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-slate-400">Pincode</dt>
                    <dd className="font-mono">{detailOrder.pincode}</dd>
                  </div>
                  <div className="pt-1 border-t border-slate-100 text-slate-700">{detailOrder.deliveryAddress}</div>
                </dl>
              </div>
            </div>

            <div className="rounded-lg border border-slate-200/80 p-3.5 text-xs space-y-2.5">
              <div className="flex items-center gap-1.5 font-semibold text-slate-900">
                <Clock className="h-3.5 w-3.5 text-slate-400" />
                Timeline
              </div>
              <div className="grid grid-cols-2 gap-3 text-slate-600">
                <div>
                  <div className="text-[11px] text-slate-400">Created</div>
                  <div className="font-medium text-slate-800">{formatDateTime(detailOrder.createdAt)}</div>
                </div>
                <div>
                  <div className="text-[11px] text-slate-400">Dispatched</div>
                  <div className="font-medium text-slate-800">{formatDateTime(detailOrder.dispatchedAt)}</div>
                </div>
                <div>
                  <div className="text-[11px] text-slate-400">Delivered</div>
                  <div className="font-medium text-slate-800">{formatDateTime(detailOrder.deliveredOn)}</div>
                </div>
                <div>
                  <div className="text-[11px] text-slate-400">Updated</div>
                  <div className="font-medium text-slate-800">{formatDateTime(detailOrder.updatedAt)}</div>
                </div>
              </div>
            </div>

            <JsonInspector data={detailOrder} />
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        onClose={() => setCancelTarget(null)}
        onConfirm={confirmCancel}
        loading={cancelling}
        title={`Cancel Order #${cancelTarget?.orderId}?`}
        description={`This will cancel dispatch order ${cancelTarget?.bankOrderRef || `#${cancelTarget?.orderId}`} and restore the reserved product stock.`}
        confirmLabel="Cancel Order"
        variant="destructive"
      />
    </div>
  )
}
