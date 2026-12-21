import { useEffect, useMemo, useState } from 'react'
import { Truck, Search, Trash2, RefreshCw, Eye, EyeOff, Plus } from 'lucide-react'
import { dispatcherApi } from '../api'
import { DISPATCHER_SERVICES, STATES } from '../constants'
import { formatCurrency, formatEnum } from '../utils/format'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow, TableSkeleton } from './ui/Table'
import { Drawer } from './ui/Drawer'
import { ConfirmDialog } from './ui/ConfirmDialog'
import { Pagination } from './ui/Pagination'
import { EmptyState } from './ui/EmptyState'
import { JsonInspector } from './ui/JsonInspector'

export default function DispatchersTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 10 })
  const [pageSize, setPageSize] = useState(10)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [lookupId, setLookupId] = useState('')
  const [searchQuery, setSearchQuery] = useState('')
  const [detailDispatcher, setDetailDispatcher] = useState(null)
  const [deleteTarget, setDeleteTarget] = useState(null)
  const [deleting, setDeleting] = useState(false)
  const [stateFilter, setStateFilter] = useState('')
  const [showApiKey, setShowApiKey] = useState(false)

  const [form, setForm] = useState({
    name: '',
    email: '',
    apiBaseURL: '',
    apiKey: '',
    avgOrderCost: '0.00',
    servicesOffered: [],
    serviceableStates: []
  })

  const loadDispatchers = async (pageNo = 0, size = pageSize) => {
    setLoading(true)
    try {
      const data = await dispatcherApi.list(pageNo, size)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadDispatchers(0, pageSize)
  }, [])

  const toggleItem = (field, value) => {
    setForm((prev) => {
      const exists = prev[field].includes(value)
      return {
        ...prev,
        [field]: exists ? prev[field].filter((v) => v !== value) : [...prev[field], value]
      }
    })
  }

  const handleCreate = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      const res = await dispatcherApi.create({
        ...form,
        avgOrderCost: form.avgOrderCost ? Number(form.avgOrderCost) : 0
      })
      notify('success', res.message || 'Dispatcher created')
      setForm({ name: '', email: '', apiBaseURL: '', apiKey: '', avgOrderCost: '0.00', servicesOffered: [], serviceableStates: [] })
      setCreateOpen(false)
      loadDispatchers(0, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setSubmitting(false)
    }
  }

  const handleLookup = async (e) => {
    e.preventDefault()
    if (!lookupId) return
    try {
      const res = await dispatcherApi.getById(lookupId)
      setDetailDispatcher(res.resource)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const confirmDelete = async () => {
    if (!deleteTarget) return
    setDeleting(true)
    try {
      const res = await dispatcherApi.remove(deleteTarget.dispatcherId)
      notify('success', res?.message || `Deleted dispatcher ${deleteTarget.name}`)
      setDeleteTarget(null)
      if (detailDispatcher?.dispatcherId === deleteTarget.dispatcherId) setDetailDispatcher(null)
      loadDispatchers(page.currentPage, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setDeleting(false)
    }
  }

  const filteredStates = STATES.filter((s) =>
    s.toLowerCase().includes(stateFilter.trim().toLowerCase()) ||
    formatEnum(s).toLowerCase().includes(stateFilter.trim().toLowerCase())
  )

  const items = page.items || []
  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    if (!q) return items
    return items.filter(
      (d) =>
        String(d.dispatcherId).includes(q) ||
        (d.name || '').toLowerCase().includes(q) ||
        (d.email || '').toLowerCase().includes(q)
    )
  }, [items, searchQuery])

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="space-y-4">
          <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
            <div>
              <CardTitle>Courier Dispatchers</CardTitle>
              <CardDescription>
                Active courier partners scored by cost, delivery speed, success rate, and current load.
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
                <Button type="submit" variant="outline" size="sm">
                  <Search className="h-3.5 w-3.5" />
                  Lookup
                </Button>
              </form>
              <Button type="button" variant="outline" size="sm" onClick={() => loadDispatchers(page.currentPage, pageSize)}>
                <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
                Refresh
              </Button>
              <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
                <Plus className="h-3.5 w-3.5" />
                Add Dispatcher
              </Button>
            </div>
          </div>

          <div className="relative w-full sm:w-72">
            <Search className="h-3.5 w-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <Input
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Filter by partner name or email..."
              className="h-8 pl-8 text-xs"
            />
          </div>
        </CardHeader>

        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>ID</TableHead>
                <TableHead>Partner</TableHead>
                <TableHead>Avg Cost</TableHead>
                <TableHead>Services Offered</TableHead>
                <TableHead>State Coverage</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableSkeleton rows={5} cols={6} />
              ) : filteredItems.length ? (
                filteredItems.map((d) => (
                  <TableRow key={d.dispatcherId}>
                    <TableCell className="font-mono text-xs text-slate-500">#{d.dispatcherId}</TableCell>
                    <TableCell>
                      <div className="font-medium text-slate-900">{d.name}</div>
                      <div className="text-xs text-slate-500">{d.email}</div>
                    </TableCell>
                    <TableCell className="font-mono tabular-nums text-xs font-semibold text-slate-900">
                      {formatCurrency(d.avgOrderCost)}
                    </TableCell>
                    <TableCell>
                      <div className="flex flex-wrap gap-1">
                        {(d.servicesOffered || []).map((s) => (
                          <Badge key={s} variant="secondary">{formatEnum(s)}</Badge>
                        ))}
                      </div>
                    </TableCell>
                    <TableCell>
                      <div className="flex flex-wrap gap-1 max-w-[260px]">
                        {(d.serviceableStates || []).slice(0, 3).map((s) => (
                          <Badge key={s} variant="outline">{formatEnum(s)}</Badge>
                        ))}
                        {(d.serviceableStates || []).length > 3 && (
                          <Badge variant="outline">+{d.serviceableStates.length - 3} more</Badge>
                        )}
                      </div>
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="inline-flex items-center gap-1">
                        <Button
                          variant="outline"
                          size="xs"
                          onClick={() => setDetailDispatcher(d)}
                        >
                          <Eye className="h-3 w-3" />
                          Inspect
                        </Button>
                        <Button
                          variant="ghost"
                          size="icon"
                          className="text-rose-600 hover:bg-rose-50 hover:text-rose-700"
                          onClick={() => setDeleteTarget(d)}
                          aria-label={`Delete ${d.name}`}
                        >
                          <Trash2 className="h-4 w-4" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow className="hover:bg-transparent">
                  <TableCell colSpan={6} className="p-0">
                    <EmptyState
                      icon={Truck}
                      title={items.length ? 'No matching dispatchers' : 'No dispatcher partners configured'}
                      description={
                        items.length
                          ? 'Try clearing your search filter.'
                          : 'Click "Add Dispatcher" to configure your first courier partner.'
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
            itemLabel="dispatchers"
            onPageChange={(p) => loadDispatchers(p, pageSize)}
            onPageSizeChange={(size) => {
              setPageSize(size)
              loadDispatchers(0, size)
            }}
          />
        </CardContent>
      </Card>

      <Drawer
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Add Dispatcher Partner"
        description="Configure courier credentials, average order cost, services, and serviceable states."
        width="max-w-xl"
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
            <div>
              <Label>Partner Name</Label>
              <Input
                required
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                placeholder="BlueDart Express"
              />
            </div>
            <div>
              <Label>Contact Email</Label>
              <Input
                type="email"
                required
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                placeholder="ops@bluedart.example"
              />
            </div>
            <div>
              <Label>API Base URL</Label>
              <Input
                type="url"
                value={form.apiBaseURL}
                onChange={(e) => setForm({ ...form, apiBaseURL: e.target.value })}
                placeholder="http://localhost:9001"
              />
            </div>
            <div>
              <Label>Avg Order Cost (₹)</Label>
              <Input
                type="number"
                step="0.01"
                min="0"
                value={form.avgOrderCost}
                onChange={(e) => setForm({ ...form, avgOrderCost: e.target.value })}
              />
            </div>
            <div className="sm:col-span-2">
              <Label>Partner API Key</Label>
              <div className="relative">
                <Input
                  type={showApiKey ? 'text' : 'password'}
                  value={form.apiKey}
                  onChange={(e) => setForm({ ...form, apiKey: e.target.value })}
                  placeholder="secret-key"
                  className="pr-9 font-mono text-xs"
                />
                <button
                  type="button"
                  onClick={() => setShowApiKey((v) => !v)}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 cursor-pointer"
                  aria-label={showApiKey ? 'Hide API key' : 'Show API key'}
                >
                  {showApiKey ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
                </button>
              </div>
            </div>
          </div>

          <div>
            <Label>Services Offered ({form.servicesOffered.length})</Label>
            <div className="flex flex-wrap gap-1.5 rounded-lg border border-slate-200 p-2.5 bg-slate-50/40">
              {DISPATCHER_SERVICES.map((svc) => {
                const selected = form.servicesOffered.includes(svc)
                return (
                  <button
                    type="button"
                    key={svc}
                    onClick={() => toggleItem('servicesOffered', svc)}
                    className={`rounded-md px-2.5 py-1 text-xs font-medium transition-colors cursor-pointer border ${
                      selected
                        ? 'bg-slate-900 text-white border-slate-900'
                        : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-100'
                    }`}
                  >
                    {formatEnum(svc)}
                  </button>
                )
              })}
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between mb-1.5">
              <Label className="mb-0">Serviceable States ({form.serviceableStates.length}/{STATES.length})</Label>
              <div className="flex items-center gap-2 text-[11px]">
                <button
                  type="button"
                  onClick={() => setForm((p) => ({ ...p, serviceableStates: [...STATES] }))}
                  className="font-medium text-slate-700 hover:text-slate-950 cursor-pointer"
                >
                  Select All
                </button>
                <span className="text-slate-300">·</span>
                <button
                  type="button"
                  onClick={() => setForm((p) => ({ ...p, serviceableStates: [] }))}
                  className="font-medium text-slate-500 hover:text-slate-900 cursor-pointer"
                >
                  Clear
                </button>
              </div>
            </div>
            <Input
              type="text"
              placeholder="Filter states..."
              value={stateFilter}
              onChange={(e) => setStateFilter(e.target.value)}
              className="h-8 text-xs mb-2"
            />
            <div className="flex flex-wrap gap-1.5 max-h-48 overflow-y-auto rounded-lg border border-slate-200 p-2.5 bg-slate-50/40">
              {filteredStates.map((st) => {
                const selected = form.serviceableStates.includes(st)
                return (
                  <button
                    type="button"
                    key={st}
                    onClick={() => toggleItem('serviceableStates', st)}
                    className={`rounded-md px-2 py-0.5 text-[11px] font-medium transition-colors cursor-pointer border ${
                      selected
                        ? 'bg-slate-900 text-white border-slate-900'
                        : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-100'
                    }`}
                  >
                    {formatEnum(st)}
                  </button>
                )
              })}
            </div>
          </div>

          <div className="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)} disabled={submitting}>
              Cancel
            </Button>
            <Button type="submit" disabled={submitting}>
              <Truck className="h-3.5 w-3.5" />
              {submitting ? 'Creating...' : 'Create Dispatcher'}
            </Button>
          </div>
        </form>
      </Drawer>

      <Drawer
        open={Boolean(detailDispatcher)}
        onClose={() => setDetailDispatcher(null)}
        title={`${detailDispatcher?.name || 'Dispatcher'} (#${detailDispatcher?.dispatcherId})`}
        description={detailDispatcher?.email}
        width="max-w-lg"
      >
        {detailDispatcher && (
          <div className="space-y-4 text-xs">
            <div className="grid grid-cols-2 gap-3 rounded-lg border border-slate-200/80 bg-slate-50/60 p-3.5">
              <div>
                <div className="text-slate-400">Average Order Cost</div>
                <div className="mt-1 font-mono text-sm font-semibold text-slate-900">
                  {formatCurrency(detailDispatcher.avgOrderCost)}
                </div>
              </div>
              <div>
                <div className="text-slate-400">Services Offered</div>
                <div className="mt-1 flex flex-wrap gap-1">
                  {(detailDispatcher.servicesOffered || []).map((s) => (
                    <Badge key={s} variant="secondary">{formatEnum(s)}</Badge>
                  ))}
                </div>
              </div>
            </div>

            <div>
              <div className="font-semibold text-slate-900 mb-2">
                Serviceable States ({(detailDispatcher.serviceableStates || []).length})
              </div>
              <div className="flex flex-wrap gap-1.5 max-h-60 overflow-y-auto rounded-lg border border-slate-200/80 p-3">
                {(detailDispatcher.serviceableStates || []).map((st) => (
                  <Badge key={st} variant="outline">{formatEnum(st)}</Badge>
                ))}
              </div>
            </div>

            <JsonInspector data={detailDispatcher} />
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
        loading={deleting}
        title={`Delete Dispatcher ${deleteTarget?.name}?`}
        description={`Are you sure you want to remove ${deleteTarget?.name} (#${deleteTarget?.dispatcherId})? This action cannot be undone.`}
        confirmLabel="Delete Dispatcher"
        variant="destructive"
      />
    </div>
  )
}
