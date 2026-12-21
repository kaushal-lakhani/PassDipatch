import { useEffect, useState } from 'react'
import { SlidersHorizontal, Trash2, RefreshCw } from 'lucide-react'
import { ruleApi } from '../api'
import { CUSTOMER_TYPES, DISPATCHER_SERVICES } from '../constants'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label, Select } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from './ui/Table'

export default function RulesTab({ notify }) {
  const [createScope, setCreateScope] = useState('default')
  const [createBankId, setCreateBankId] = useState('')

  const [viewFilter, setViewFilter] = useState('all')
  const [filterBankId, setFilterBankId] = useState('')

  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 5 })
  const [loading, setLoading] = useState(false)

  const [form, setForm] = useState({
    customerType: CUSTOMER_TYPES[0],
    serviceType: DISPATCHER_SERVICES[0],
    preferredDispatcherId: '',
    priority: 1
  })

  const loadRules = async (pageNo = 0, targetFilter = viewFilter, targetBankId = filterBankId) => {
    if (targetFilter === 'bank' && !targetBankId) {
      setPage({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 5 })
      return
    }
    setLoading(true)
    try {
      let data
      if (targetFilter === 'all') {
        data = await ruleApi.listAll(pageNo, 5)
      } else if (targetFilter === 'default') {
        data = await ruleApi.listDefault(pageNo, 5)
      } else {
        data = await ruleApi.listByBank(targetBankId, pageNo, 5)
      }
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (viewFilter === 'all' || viewFilter === 'default') {
      loadRules(0, viewFilter, filterBankId)
    }
  }, [viewFilter])

  const handleCreate = async (e) => {
    e.preventDefault()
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
      setForm({ ...form, preferredDispatcherId: '', priority: 1 })
      loadRules(0)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleDelete = async (ruleId) => {
    try {
      const res = await ruleApi.remove(ruleId)
      notify('success', res?.message || `Deleted rule ${ruleId}`)
      loadRules(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <Card className="lg:col-span-4">
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <SlidersHorizontal className="h-4 w-4 text-zinc-500" />
            Create Dispatch Rule
          </CardTitle>
          <CardDescription>Bank-specific rules override defaults. If neither exists, scoring picks the best dispatcher.</CardDescription>
        </CardHeader>
        <CardContent>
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
                <Label>Bank ID</Label>
                <Input
                  type="number"
                  min="1"
                  required
                  value={createBankId}
                  onChange={(e) => setCreateBankId(e.target.value)}
                  placeholder="1"
                />
              </div>
            )}

            <div>
              <Label>Customer Type</Label>
              <Select value={form.customerType} onChange={(e) => setForm({ ...form, customerType: e.target.value })}>
                {CUSTOMER_TYPES.map((ct) => <option key={ct} value={ct}>{ct}</option>)}
              </Select>
            </div>

            <div>
              <Label>Service Type</Label>
              <Select value={form.serviceType} onChange={(e) => setForm({ ...form, serviceType: e.target.value })}>
                {DISPATCHER_SERVICES.map((svc) => <option key={svc} value={svc}>{svc}</option>)}
              </Select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Preferred Dispatcher</Label>
                <Input
                  type="number"
                  min="1"
                  value={form.preferredDispatcherId}
                  onChange={(e) => setForm({ ...form, preferredDispatcherId: e.target.value })}
                  placeholder="Auto (Score)"
                />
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

            <Button type="submit" className="w-full">
              {createScope === 'default' ? 'Create Default Rule' : 'Create Bank Rule'}
            </Button>
          </form>
        </CardContent>
      </Card>

      <Card className="lg:col-span-8">
        <CardHeader className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 space-y-0">
          <div>
            <CardTitle>
              {viewFilter === 'all'
                ? 'All Dispatch Rules'
                : viewFilter === 'default'
                  ? 'Default Rules'
                  : `Bank #${filterBankId || '?'} Rules`}
            </CardTitle>
            <CardDescription>Duplicate priorities and duplicate service mappings per customer type are rejected.</CardDescription>
          </div>
          <div className="flex items-center gap-2">
            <Select
              value={viewFilter}
              onChange={(e) => setViewFilter(e.target.value)}
              className="w-36"
            >
              <option value="all">All Rules</option>
              <option value="default">Default Only</option>
              <option value="bank">By Bank ID</option>
            </Select>
            {viewFilter === 'bank' && (
              <>
                <Input
                  type="number"
                  min="1"
                  placeholder="Bank ID"
                  value={filterBankId}
                  onChange={(e) => setFilterBankId(e.target.value)}
                  className="w-24"
                />
                <Button type="button" variant="outline" size="sm" onClick={() => loadRules(0, 'bank', filterBankId)}>
                  <RefreshCw className="h-3.5 w-3.5" />
                  Load
                </Button>
              </>
            )}
          </div>
        </CardHeader>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Rule</TableHead>
                <TableHead>Scope</TableHead>
                <TableHead>Customer</TableHead>
                <TableHead>Service</TableHead>
                <TableHead>Preferred</TableHead>
                <TableHead>Priority</TableHead>
                <TableHead className="text-right">Action</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={7} className="text-center py-8 text-zinc-400">Loading rules...</TableCell>
                </TableRow>
              ) : page.items?.length ? (
                page.items.map((r) => (
                  <TableRow key={r.ruleId}>
                    <TableCell className="font-mono text-xs text-zinc-500">#{r.ruleId}</TableCell>
                    <TableCell>
                      <Badge variant={r.bankId ? 'default' : 'outline'}>
                        {r.bankId ? `Bank #${r.bankId}` : 'DEFAULT'}
                      </Badge>
                    </TableCell>
                    <TableCell><Badge variant="secondary">{r.customerType}</Badge></TableCell>
                    <TableCell><Badge variant="secondary">{r.serviceType}</Badge></TableCell>
                    <TableCell className="text-xs text-zinc-600">
                      {r.preferredDispatcherId ? `Dispatcher #${r.preferredDispatcherId}` : 'Auto (Scored)'}
                    </TableCell>
                    <TableCell className="font-mono text-xs font-semibold">P{r.priority}</TableCell>
                    <TableCell className="text-right">
                      <Button
                        variant="ghost"
                        size="icon"
                        className="text-red-600 hover:bg-red-50 hover:text-red-700"
                        onClick={() => handleDelete(r.ruleId)}
                      >
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow>
                  <TableCell colSpan={7} className="text-center py-8 text-zinc-400">No rules configured.</TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>

          <div className="flex items-center justify-between border-t border-zinc-100 px-5 py-3 text-xs text-zinc-500">
            <span>
              Total <strong className="text-zinc-900">{page.totalItems}</strong> rules · Page {page.currentPage + 1} of {Math.max(page.totalPages, 1)}
            </span>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page.currentPage <= 0} onClick={() => loadRules(page.currentPage - 1)}>
                Previous
              </Button>
              <Button variant="outline" size="sm" disabled={page.currentPage + 1 >= page.totalPages} onClick={() => loadRules(page.currentPage + 1)}>
                Next
              </Button>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
