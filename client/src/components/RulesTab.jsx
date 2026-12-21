import { useEffect, useState } from 'react'
import { SlidersHorizontal, Trash2, RefreshCw, Plus } from 'lucide-react'
import { bankApi, dispatcherApi, ruleApi } from '../api'
import { CUSTOMER_TYPES, DISPATCHER_SERVICES } from '../constants'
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

export default function RulesTab({ notify }) {
  const [createOpen, setCreateOpen] = useState(false)
  const [createScope, setCreateScope] = useState('default')
  const [createBankId, setCreateBankId] = useState('')

  const [viewFilter, setViewFilter] = useState('all')
  const [filterBankId, setFilterBankId] = useState('')

  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 10 })
  const [pageSize, setPageSize] = useState(10)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const [banks, setBanks] = useState([])
  const [dispatchers, setDispatchers] = useState([])

  const [form, setForm] = useState({
    customerType: CUSTOMER_TYPES[0],
    serviceType: DISPATCHER_SERVICES[0],
    preferredDispatcherId: '',
    priority: 1
  })

  const loadRules = async (pageNo = 0, targetFilter = viewFilter, targetBankId = filterBankId, size = pageSize) => {
    if (targetFilter === 'bank' && !targetBankId) {
      setPage({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: size })
      return
    }
    setLoading(true)
    try {
      let data
      if (targetFilter === 'all') {
        data = await ruleApi.listAll(pageNo, size)
      } else if (targetFilter === 'default') {
        data = await ruleApi.listDefault(pageNo, size)
      } else {
        data = await ruleApi.listByBank(targetBankId, pageNo, size)
      }
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    Promise.all([bankApi.list(0, 100), dispatcherApi.list(0, 100)])
      .then(([bankData, dispatcherData]) => {
        const bankItems = bankData?.items || []
        setBanks(bankItems)
        setDispatchers(dispatcherData?.items || [])
        if (bankItems[0]?.bankId) {
          setCreateBankId((prev) => prev || String(bankItems[0].bankId))
        }
      })
      .catch(() => {})
  }, [])

  useEffect(() => {
    if (viewFilter === 'all' || viewFilter === 'default') {
      loadRules(0, viewFilter, filterBankId, pageSize)
    }
  }, [viewFilter])

  const handleCreate = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    const payload = {
      customerType: form.customerType,
      serviceType: form.serviceType,
      preferredDispatcherId: form.preferredDispatcherId ? Number(form.preferredDispatcherId) : null,
      priority: Number(form.priority) || 1
    }

    try {
      const res =
        createScope === 'default'
          ? await ruleApi.createDefault(payload)
          : await ruleApi.createForBank(createBankId, payload)
      notify('success', res.message || 'Rule created')
      setForm((prev) => ({ ...prev, preferredDispatcherId: '', priority: 1 }))
      setCreateOpen(false)
      loadRules(0, viewFilter, filterBankId, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setSubmitting(false)
    }
  }

  const confirmDelete = async () => {
    if (!deleteTarget) return
    setDeleting(true)
    try {
      const res = await ruleApi.remove(deleteTarget.ruleId)
      notify('success', res?.message || `Deleted rule #${deleteTarget.ruleId}`)
      setDeleteTarget(null)
      loadRules(page.currentPage, viewFilter, filterBankId, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setDeleting(false)
    }
  }

  const bankLookup = Object.fromEntries(banks.map((b) => [b.bankId, b.bankCode]))
  const dispatcherLookup = Object.fromEntries(dispatchers.map((d) => [d.dispatcherId, d.name]))

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="space-y-4">
          <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
            <div>
              <CardTitle>
                {viewFilter === 'all'
                  ? 'All Dispatch Rules'
                  : viewFilter === 'default'
                    ? 'Default Routing Rules'
                    : `Bank ${bankLookup[Number(filterBankId)] || `#${filterBankId || '?'}`} Rules`}
              </CardTitle>
              <CardDescription>
                Bank-specific rules override defaults. Duplicate priorities and duplicate service mappings per customer type are rejected.
              </CardDescription>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => loadRules(page.currentPage, viewFilter, filterBankId, pageSize)}
              >
                <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
                Refresh
              </Button>
              <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
                <Plus className="h-3.5 w-3.5" />
                Create Rule
              </Button>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <div className="flex items-center gap-1.5">
              {[
                { id: 'all', label: 'All Rules' },
                { id: 'default', label: 'Default Only' },
                { id: 'bank', label: 'By Bank' }
              ].map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setViewFilter(tab.id)}
                  className={`rounded-lg px-2.5 py-1 text-xs font-medium transition-colors cursor-pointer ${
                    viewFilter === tab.id
                      ? 'bg-slate-900 text-white'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200/80 hover:text-slate-900'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            {viewFilter === 'bank' && (
              <div className="flex items-center gap-1.5">
                {banks.length > 0 ? (
                  <Select
                    value={filterBankId}
                    onChange={(e) => {
                      const val = e.target.value
                      setFilterBankId(val)
                      if (val) loadRules(0, 'bank', val, pageSize)
                    }}
                    className="w-44 h-8 text-xs"
                  >
                    <option value="">Select bank...</option>
                    {banks.map((b) => (
                      <option key={b.bankId} value={b.bankId}>
                        {b.bankCode} · {b.bankName} (#{b.bankId})
                      </option>
                    ))}
                  </Select>
                ) : (
                  <>
                    <Input
                      type="number"
                      min="1"
                      placeholder="Bank ID"
                      value={filterBankId}
                      onChange={(e) => setFilterBankId(e.target.value)}
                      className="w-24 h-8 text-xs"
                    />
                    <Button type="button" variant="outline" size="sm" onClick={() => loadRules(0, 'bank', filterBankId, pageSize)}>
                      Load
                    </Button>
                  </>
                )}
              </div>
            )}
          </div>
        </CardHeader>

        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Rule</TableHead>
                <TableHead>Scope</TableHead>
                <TableHead>Customer Type</TableHead>
                <TableHead>Service Type</TableHead>
                <TableHead>Preferred Dispatcher</TableHead>
                <TableHead>Priority</TableHead>
                <TableHead>Created</TableHead>
                <TableHead className="text-right">Action</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableSkeleton rows={5} cols={8} />
              ) : page.items?.length ? (
                page.items.map((r) => (
                  <TableRow key={r.ruleId}>
                    <TableCell className="font-mono text-xs text-slate-500">#{r.ruleId}</TableCell>
                    <TableCell>
                      <Badge variant={r.bankId ? 'default' : 'outline'}>
                        {r.bankId ? (bankLookup[r.bankId] ? `${bankLookup[r.bankId]} (#${r.bankId})` : `Bank #${r.bankId}`) : 'DEFAULT'}
                      </Badge>
                    </TableCell>
                    <TableCell><Badge variant="secondary">{formatEnum(r.customerType)}</Badge></TableCell>
                    <TableCell><Badge variant="secondary">{formatEnum(r.serviceType)}</Badge></TableCell>
                    <TableCell className="text-xs text-slate-700 font-medium">
                      {r.preferredDispatcherId
                        ? (dispatcherLookup[r.preferredDispatcherId] || `Dispatcher #${r.preferredDispatcherId}`)
                        : <span className="text-slate-400 font-normal">Auto (Scored)</span>}
                    </TableCell>
                    <TableCell className="font-mono text-xs font-semibold">P{r.priority}</TableCell>
                    <TableCell className="text-xs text-slate-500 whitespace-nowrap">
                      {formatDateTime(r.createdAt)}
                    </TableCell>
                    <TableCell className="text-right">
                      <Button
                        variant="ghost"
                        size="icon"
                        className="text-rose-600 hover:bg-rose-50 hover:text-rose-700"
                        onClick={() => setDeleteTarget(r)}
                        aria-label={`Delete rule ${r.ruleId}`}
                      >
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow className="hover:bg-transparent">
                  <TableCell colSpan={8} className="p-0">
                    <EmptyState
                      icon={SlidersHorizontal}
                      title="No dispatch rules found"
                      description="Click 'Create Rule' to configure default or bank-specific routing priorities."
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
            itemLabel="rules"
            onPageChange={(p) => loadRules(p, viewFilter, filterBankId, pageSize)}
            onPageSizeChange={(size) => {
              setPageSize(size)
              loadRules(0, viewFilter, filterBankId, size)
            }}
          />
        </CardContent>
      </Card>

      <Drawer
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Create Dispatch Rule"
        description="Bank-specific rules override defaults. If neither exists, scoring picks the best dispatcher."
        width="max-w-md"
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <div>
            <Label>Rule Scope</Label>
            <Select value={createScope} onChange={(e) => setCreateScope(e.target.value)}>
              <option value="default">Default (Base Rule)</option>
              <option value="bank">Bank-Specific Override</option>
            </Select>
          </div>

          {createScope === 'bank' && (
            <div>
              <Label>Target Bank</Label>
              {banks.length > 0 ? (
                <Select
                  required
                  value={createBankId}
                  onChange={(e) => setCreateBankId(e.target.value)}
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
                  value={createBankId}
                  onChange={(e) => setCreateBankId(e.target.value)}
                  placeholder="1"
                />
              )}
            </div>
          )}

          <div>
            <Label>Customer Type</Label>
            <Select value={form.customerType} onChange={(e) => setForm({ ...form, customerType: e.target.value })}>
              {CUSTOMER_TYPES.map((ct) => <option key={ct} value={ct}>{formatEnum(ct)}</option>)}
            </Select>
          </div>

          <div>
            <Label>Service Type</Label>
            <Select value={form.serviceType} onChange={(e) => setForm({ ...form, serviceType: e.target.value })}>
              {DISPATCHER_SERVICES.map((svc) => <option key={svc} value={svc}>{formatEnum(svc)}</option>)}
            </Select>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <Label>Preferred Dispatcher</Label>
              {dispatchers.length > 0 ? (
                <Select
                  value={form.preferredDispatcherId}
                  onChange={(e) => setForm({ ...form, preferredDispatcherId: e.target.value })}
                >
                  <option value="">Auto (Score-Based)</option>
                  {dispatchers.map((d) => (
                    <option key={d.dispatcherId} value={d.dispatcherId}>
                      {d.name} (#{d.dispatcherId})
                    </option>
                  ))}
                </Select>
              ) : (
                <Input
                  type="number"
                  min="1"
                  value={form.preferredDispatcherId}
                  onChange={(e) => setForm({ ...form, preferredDispatcherId: e.target.value })}
                  placeholder="Auto (Score)"
                />
              )}
            </div>
            <div>
              <Label>Priority</Label>
              <Input
                type="number"
                min="1"
                required
                value={form.priority}
                onChange={(e) => setForm({ ...form, priority: e.target.value })}
              />
            </div>
          </div>

          <div className="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)} disabled={submitting}>
              Cancel
            </Button>
            <Button type="submit" disabled={submitting}>
              <SlidersHorizontal className="h-3.5 w-3.5" />
              {submitting
                ? 'Saving Rule...'
                : createScope === 'default'
                  ? 'Create Default Rule'
                  : 'Create Bank Rule'}
            </Button>
          </div>
        </form>
      </Drawer>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
        loading={deleting}
        title={`Delete Rule #${deleteTarget?.ruleId}?`}
        description={`Remove the ${formatEnum(deleteTarget?.customerType)} → ${formatEnum(deleteTarget?.serviceType)} (P${deleteTarget?.priority}) routing rule?`}
        confirmLabel="Delete Rule"
        variant="destructive"
      />
    </div>
  )
}
