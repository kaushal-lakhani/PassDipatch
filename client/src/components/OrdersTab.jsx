import { useEffect, useState } from 'react'
import { Send, Search, MapPin, Ban, Eye } from 'lucide-react'
import { orderApi } from '../api'
import { CUSTOMER_TYPES, STATES } from '../constants'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label, Select } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from './ui/Table'
import { Dialog } from './ui/Dialog'

function statusVariant(status) {
  switch (status) {
    case 'DELIVERED':
    case 'DISPATCHED':
      return 'success'
    case 'IN_TRANSIT':
    case 'ASSIGNED':
      return 'warning'
    case 'FAILED':
    case 'CANCELLED':
      return 'destructive'
    default:
      return 'secondary'
  }
}

export default function OrdersTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 5 })
  const [loading, setLoading] = useState(false)
  const [lookupId, setLookupId] = useState('')
  const [detailModal, setDetailModal] = useState(null)
  const [apiKey, setApiKey] = useState('')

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

  const loadOrders = async (pageNo = 0) => {
    setLoading(true)
    try {
      const data = await orderApi.list(pageNo, 5)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadOrders(0)
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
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
      setDetailModal({ title: 'Order Dispatched', data: res.resource })
      setForm({
        ...form,
        bankOrderRef: '',
        recipientName: '',
        recipientPhone: '',
        deliveryAddress: '',
        pincode: ''
      })
      loadOrders(0)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleLookup = async (e) => {
    e.preventDefault()
    if (!lookupId) return
    try {
      const res = await orderApi.getById(lookupId)
      setDetailModal({ title: `Order #${lookupId}`, data: res.resource })
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleTrack = async (id) => {
    try {
      const res = await orderApi.track(id)
      setDetailModal({ title: `Tracking · Order #${id}`, data: res.resource })
      notify('success', res.message || 'Tracking status updated')
      loadOrders(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleCancel = async (id) => {
    try {
      const res = await orderApi.cancel(id)
      setDetailModal({ title: `Cancelled · Order #${id}`, data: res.resource })
      notify('success', res.message || 'Order cancelled')
      loadOrders(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <Card className="lg:col-span-4">
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Send className="h-4 w-4 text-zinc-500" />
            Dispatch Order
          </CardTitle>
          <CardDescription>Routes via rule engine or scoring, deducts stock, and dispatches to partner.</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleCreate} className="space-y-3">
            <div>
              <Label>Bank X-API-Key (Optional)</Label>
              <Input
                value={apiKey}
                onChange={(e) => setApiKey(e.target.value)}
                placeholder="HDFC_xxxxxxxx..."
                className="font-mono text-xs"
              />
            </div>
            <div>
              <Label>Bank Order Ref</Label>
              <Input
                required
                value={form.bankOrderRef}
                onChange={(e) => setForm({ ...form, bankOrderRef: e.target.value })}
                placeholder="HDFC-ORD-1001"
                className="font-mono"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Bank ID</Label>
                <Input
                  type="number"
                  min="1"
                  required
                  value={form.bankId}
                  onChange={(e) => setForm({ ...form, bankId: e.target.value })}
                  placeholder="1"
                />
              </div>
              <div>
                <Label>Product ID</Label>
                <Input
                  type="number"
                  min="1"
                  required
                  value={form.productId}
                  onChange={(e) => setForm({ ...form, productId: e.target.value })}
                  placeholder="1"
                />
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Customer Type</Label>
                <Select value={form.customerType} onChange={(e) => setForm({ ...form, customerType: e.target.value })}>
                  {CUSTOMER_TYPES.map((ct) => <option key={ct} value={ct}>{ct}</option>)}
                </Select>
              </div>
              <div>
                <Label>Destination State</Label>
                <Select value={form.destinationState} onChange={(e) => setForm({ ...form, destinationState: e.target.value })}>
                  {STATES.map((st) => <option key={st} value={st}>{st}</option>)}
                </Select>
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Recipient Name</Label>
                <Input
                  required
                  value={form.recipientName}
                  onChange={(e) => setForm({ ...form, recipientName: e.target.value })}
                  placeholder="Aarav Sharma"
                />
              </div>
              <div>
                <Label>Phone</Label>
                <Input
                  required
                  value={form.recipientPhone}
                  onChange={(e) => setForm({ ...form, recipientPhone: e.target.value })}
                  placeholder="9876543210"
                />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div className="col-span-2">
                <Label>Delivery Address</Label>
                <Input
                  required
                  value={form.deliveryAddress}
                  onChange={(e) => setForm({ ...form, deliveryAddress: e.target.value })}
                  placeholder="12 MG Road"
                />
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
              </div>
            </div>
            <Button type="submit" className="w-full">Create & Dispatch Order</Button>
          </form>
        </CardContent>
      </Card>

      <Card className="lg:col-span-8">
        <CardHeader className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 space-y-0">
          <div>
            <CardTitle>Dispatch Orders</CardTitle>
            <CardDescription>Live order ledger with tracking sync and cancellation.</CardDescription>
          </div>
          <form onSubmit={handleLookup} className="flex items-center gap-2">
            <Input
              type="number"
              min="1"
              placeholder="Order ID"
              value={lookupId}
              onChange={(e) => setLookupId(e.target.value)}
              className="w-28"
            />
            <Button type="submit" variant="outline" size="sm">
              <Search className="h-3.5 w-3.5" />
              Lookup
            </Button>
          </form>
        </CardHeader>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Order</TableHead>
                <TableHead>Bank / Product</TableHead>
                <TableHead>Routing</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Tracking</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={6} className="text-center py-8 text-zinc-400">Loading orders...</TableCell>
                </TableRow>
              ) : page.items?.length ? (
                page.items.map((o) => (
                  <TableRow key={o.orderId}>
                    <TableCell>
                      <div className="font-mono text-xs font-semibold text-zinc-900">#{o.orderId}</div>
                      <div className="text-xs font-mono text-zinc-500">{o.bankOrderRef}</div>
                    </TableCell>
                    <TableCell>
                      <div className="text-xs font-medium text-zinc-900">{o.bankCode}</div>
                      <div className="text-xs font-mono text-zinc-500">{o.productCode}</div>
                    </TableCell>
                    <TableCell>
                      <div className="text-xs font-medium text-zinc-900">{o.dispatcherName || 'Unassigned'}</div>
                      <div className="text-[11px] text-zinc-500">{o.serviceType} · {o.destinationState}</div>
                    </TableCell>
                    <TableCell>
                      <Badge variant={statusVariant(o.status)}>{o.status}</Badge>
                    </TableCell>
                    <TableCell className="font-mono text-xs text-zinc-600">{o.trackingId || '—'}</TableCell>
                    <TableCell className="text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <Button variant="ghost" size="icon" onClick={() => setDetailModal({ title: `Order #${o.orderId}`, data: o })} title="Inspect">
                          <Eye className="h-3.5 w-3.5" />
                        </Button>
                        <Button variant="outline" size="sm" onClick={() => handleTrack(o.orderId)}>
                          <MapPin className="h-3.5 w-3.5" />
                          Track
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          className="text-red-600 hover:bg-red-50 hover:text-red-700"
                          onClick={() => handleCancel(o.orderId)}
                        >
                          <Ban className="h-3.5 w-3.5" />
                          Cancel
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow>
                  <TableCell colSpan={6} className="text-center py-8 text-zinc-400">No dispatch orders yet.</TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>

          <div className="flex items-center justify-between border-t border-zinc-100 px-5 py-3 text-xs text-zinc-500">
            <span>
              Total <strong className="text-zinc-900">{page.totalItems}</strong> orders · Page {page.currentPage + 1} of {Math.max(page.totalPages, 1)}
            </span>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page.currentPage <= 0} onClick={() => loadOrders(page.currentPage - 1)}>
                Previous
              </Button>
              <Button variant="outline" size="sm" disabled={page.currentPage + 1 >= page.totalPages} onClick={() => loadOrders(page.currentPage + 1)}>
                Next
              </Button>
            </div>
          </div>
        </CardContent>
      </Card>

      <Dialog
        open={Boolean(detailModal)}
        onClose={() => setDetailModal(null)}
        title={detailModal?.title}
      >
        <pre className="rounded-lg bg-zinc-950 p-4 text-xs text-zinc-100 overflow-x-auto max-h-96">
          {JSON.stringify(detailModal?.data, null, 2)}
        </pre>
      </Dialog>
    </div>
  )
}
