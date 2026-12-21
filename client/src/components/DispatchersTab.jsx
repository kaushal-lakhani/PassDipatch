import { useEffect, useState } from 'react'
import { Truck, Search, Trash2 } from 'lucide-react'
import { dispatcherApi } from '../api'
import { DISPATCHER_SERVICES, STATES } from '../constants'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from './ui/Table'
import { Dialog } from './ui/Dialog'

export default function DispatchersTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 5 })
  const [loading, setLoading] = useState(false)
  const [lookupId, setLookupId] = useState('')
  const [lookupResult, setLookupResult] = useState(null)
  const [stateFilter, setStateFilter] = useState('')

  const [form, setForm] = useState({
    name: '',
    email: '',
    apiBaseURL: '',
    apiKey: '',
    avgOrderCost: '0.00',
    servicesOffered: [],
    serviceableStates: []
  })

  const loadDispatchers = async (pageNo = 0) => {
    setLoading(true)
    try {
      const data = await dispatcherApi.list(pageNo, 5)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadDispatchers(0)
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
    try {
      const res = await dispatcherApi.create({
        ...form,
        avgOrderCost: form.avgOrderCost ? Number(form.avgOrderCost) : 0
      })
      notify('success', res.message || 'Dispatcher created')
      setForm({ name: '', email: '', apiBaseURL: '', apiKey: '', avgOrderCost: '0.00', servicesOffered: [], serviceableStates: [] })
      loadDispatchers(0)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleLookup = async (e) => {
    e.preventDefault()
    if (!lookupId) return
    try {
      const res = await dispatcherApi.getById(lookupId)
      setLookupResult(res.resource)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleDelete = async (id) => {
    try {
      const res = await dispatcherApi.remove(id)
      notify('success', res?.message || `Deleted dispatcher ${id}`)
      loadDispatchers(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const filteredStates = STATES.filter((s) =>
    s.toLowerCase().includes(stateFilter.trim().toLowerCase())
  )

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <Card className="lg:col-span-4">
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Truck className="h-4 w-4 text-zinc-500" />
            Add Dispatcher Partner
          </CardTitle>
          <CardDescription>Configure courier credentials, average cost, services, and serviceable states.</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleCreate} className="space-y-3.5">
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
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>API Base URL</Label>
                <Input
                  value={form.apiBaseURL}
                  onChange={(e) => setForm({ ...form, apiBaseURL: e.target.value })}
                  placeholder="https://api..."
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
            </div>
            <div>
              <Label>Partner API Key</Label>
              <Input
                value={form.apiKey}
                onChange={(e) => setForm({ ...form, apiKey: e.target.value })}
                placeholder="secret-key"
              />
            </div>
            <div>
              <Label>Services Offered</Label>
              <div className="flex flex-wrap gap-1.5 rounded-md border border-zinc-200 p-2">
                {DISPATCHER_SERVICES.map((svc) => {
                  const selected = form.servicesOffered.includes(svc)
                  return (
                    <button
                      type="button"
                      key={svc}
                      onClick={() => toggleItem('servicesOffered', svc)}
                      className={`rounded-md px-2.5 py-1 text-xs font-medium transition-colors cursor-pointer border ${
                        selected
                          ? 'bg-zinc-900 text-white border-zinc-900'
                          : 'bg-zinc-50 text-zinc-700 border-zinc-200 hover:bg-zinc-100'
                      }`}
                    >
                      {svc}
                    </button>
                  )
                })}
              </div>
            </div>
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <Label className="mb-0">Serviceable States ({form.serviceableStates.length})</Label>
                <input
                  type="text"
                  placeholder="Filter states..."
                  value={stateFilter}
                  onChange={(e) => setStateFilter(e.target.value)}
                  className="text-xs border border-zinc-200 rounded px-2 py-0.5 w-32 focus:outline-none focus:ring-1 focus:ring-zinc-900"
                />
              </div>
              <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto rounded-md border border-zinc-200 p-2">
                {filteredStates.map((st) => {
                  const selected = form.serviceableStates.includes(st)
                  return (
                    <button
                      type="button"
                      key={st}
                      onClick={() => toggleItem('serviceableStates', st)}
                      className={`rounded-md px-2 py-0.5 text-[11px] font-medium transition-colors cursor-pointer border ${
                        selected
                          ? 'bg-zinc-900 text-white border-zinc-900'
                          : 'bg-zinc-50 text-zinc-600 border-zinc-200 hover:bg-zinc-100'
                      }`}
                    >
                      {st}
                    </button>
                  )
                })}
              </div>
            </div>
            <Button type="submit" className="w-full">Create Dispatcher</Button>
          </form>
        </CardContent>
      </Card>

      <Card className="lg:col-span-8">
        <CardHeader className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 space-y-0">
          <div>
            <CardTitle>Dispatchers</CardTitle>
            <CardDescription>Active courier partners scored by cost, delivery speed, success rate, and load.</CardDescription>
          </div>
          <form onSubmit={handleLookup} className="flex items-center gap-2">
            <Input
              type="number"
              min="1"
              placeholder="ID"
              value={lookupId}
              onChange={(e) => setLookupId(e.target.value)}
              className="w-24"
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
                <TableHead>ID</TableHead>
                <TableHead>Partner</TableHead>
                <TableHead>Avg Cost</TableHead>
                <TableHead>Services</TableHead>
                <TableHead>States</TableHead>
                <TableHead className="text-right">Action</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={6} className="text-center py-8 text-zinc-400">Loading dispatchers...</TableCell>
                </TableRow>
              ) : page.items?.length ? (
                page.items.map((d) => (
                  <TableRow key={d.dispatcherId}>
                    <TableCell className="font-mono text-xs text-zinc-500">#{d.dispatcherId}</TableCell>
                    <TableCell>
                      <div className="font-medium text-zinc-900">{d.name}</div>
                      <div className="text-xs text-zinc-500">{d.email}</div>
                    </TableCell>
                    <TableCell className="font-mono tabular-nums text-xs">₹{d.avgOrderCost ?? 0}</TableCell>
                    <TableCell>
                      <div className="flex flex-wrap gap-1">
                        {(d.servicesOffered || []).map((s) => <Badge key={s} variant="secondary">{s}</Badge>)}
                      </div>
                    </TableCell>
                    <TableCell>
                      <div className="flex flex-wrap gap-1 max-w-[180px]">
                        {(d.serviceableStates || []).slice(0, 3).map((s) => (
                          <Badge key={s} variant="outline">{s}</Badge>
                        ))}
                        {(d.serviceableStates || []).length > 3 && (
                          <Badge variant="outline">+{d.serviceableStates.length - 3} more</Badge>
                        )}
                      </div>
                    </TableCell>
                    <TableCell className="text-right">
                      <Button
                        variant="ghost"
                        size="icon"
                        className="text-red-600 hover:bg-red-50 hover:text-red-700"
                        onClick={() => handleDelete(d.dispatcherId)}
                      >
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow>
                  <TableCell colSpan={6} className="text-center py-8 text-zinc-400">No dispatchers found.</TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>

          <div className="flex items-center justify-between border-t border-zinc-100 px-5 py-3 text-xs text-zinc-500">
            <span>
              Total <strong className="text-zinc-900">{page.totalItems}</strong> dispatchers · Page {page.currentPage + 1} of {Math.max(page.totalPages, 1)}
            </span>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page.currentPage <= 0} onClick={() => loadDispatchers(page.currentPage - 1)}>
                Previous
              </Button>
              <Button variant="outline" size="sm" disabled={page.currentPage + 1 >= page.totalPages} onClick={() => loadDispatchers(page.currentPage + 1)}>
                Next
              </Button>
            </div>
          </div>
        </CardContent>
      </Card>

      <Dialog
        open={Boolean(lookupResult)}
        onClose={() => setLookupResult(null)}
        title={`Dispatcher #${lookupResult?.dispatcherId}`}
      >
        <pre className="rounded-lg bg-zinc-950 p-4 text-xs text-zinc-100 overflow-x-auto">
          {JSON.stringify(lookupResult, null, 2)}
        </pre>
      </Dialog>
    </div>
  )
}
