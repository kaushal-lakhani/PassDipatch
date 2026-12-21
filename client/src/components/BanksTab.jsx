import { useEffect, useMemo, useState } from 'react'
import { KeyRound, Copy, Check, Search, Trash2, Building2, ShieldAlert, RefreshCw, Eye, Plus } from 'lucide-react'
import { bankApi } from '../api'
import { formatDateTime } from '../utils/format'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow, TableSkeleton } from './ui/Table'
import { Dialog } from './ui/Dialog'
import { Drawer } from './ui/Drawer'
import { ConfirmDialog } from './ui/ConfirmDialog'
import { Pagination } from './ui/Pagination'
import { EmptyState } from './ui/EmptyState'
import { JsonInspector } from './ui/JsonInspector'

export default function BanksTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 10 })
  const [pageSize, setPageSize] = useState(10)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [lookupId, setLookupId] = useState('')
  const [searchQuery, setSearchQuery] = useState('')
  const [detailBank, setDetailBank] = useState(null)
  const [generatedKeyModal, setGeneratedKeyModal] = useState(null)
  const [rotateTarget, setRotateTarget] = useState(null)
  const [deleteTarget, setDeleteTarget] = useState(null)
  const [actionBusy, setActionBusy] = useState(false)
  const [copied, setCopied] = useState(false)
  const [form, setForm] = useState({ bankCode: '', bankName: '' })

  const loadBanks = async (pageNo = 0, size = pageSize) => {
    setLoading(true)
    try {
      const data = await bankApi.list(pageNo, size)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadBanks(0, pageSize)
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      const res = await bankApi.create(form)
      notify('success', res.message || 'Bank registered')
      setForm({ bankCode: '', bankName: '' })
      setCreateOpen(false)
      loadBanks(0, pageSize)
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
      const res = await bankApi.getById(lookupId)
      setDetailBank(res.resource)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const executeGenerateKey = async (bankId) => {
    setActionBusy(true)
    try {
      const res = await bankApi.generateApiKey(bankId)
      setGeneratedKeyModal(res.resource)
      setCopied(false)
      setRotateTarget(null)
      notify('success', res.message || 'API Key generated')
      loadBanks(page.currentPage, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setActionBusy(false)
    }
  }

  const handleCopy = async (text) => {
    await navigator.clipboard.writeText(text)
    setCopied(true)
    setTimeout(() => setCopied(false), 2000)
  }

  const confirmDelete = async () => {
    if (!deleteTarget) return
    setActionBusy(true)
    try {
      const res = await bankApi.remove(deleteTarget.bankId)
      notify('success', res?.message || `Deleted bank ${deleteTarget.bankCode}`)
      setDeleteTarget(null)
      if (detailBank?.bankId === deleteTarget.bankId) setDetailBank(null)
      loadBanks(page.currentPage, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setActionBusy(false)
    }
  }

  const items = page.items || []
  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    if (!q) return items
    return items.filter(
      (b) =>
        String(b.bankId).includes(q) ||
        (b.bankCode || '').toLowerCase().includes(q) ||
        (b.bankName || '').toLowerCase().includes(q) ||
        (b.apiKeyPrefix || '').toLowerCase().includes(q)
    )
  }, [items, searchQuery])

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="space-y-4">
          <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
            <div>
              <CardTitle>Partner Banks &amp; API Keys</CardTitle>
              <CardDescription>
                Only one API key is valid per bank at any time. Rotating immediately revokes the previous key.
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
              <Button type="button" variant="outline" size="sm" onClick={() => loadBanks(page.currentPage, pageSize)}>
                <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
                Refresh
              </Button>
              <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
                <Plus className="h-3.5 w-3.5" />
                Register Bank
              </Button>
            </div>
          </div>

          <div className="flex items-center justify-between gap-3">
            <div className="relative w-full sm:w-72">
              <Search className="h-3.5 w-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <Input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Filter by code, name, or key prefix..."
                className="h-8 pl-8 text-xs"
              />
            </div>
          </div>
        </CardHeader>

        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>ID</TableHead>
                <TableHead>Bank</TableHead>
                <TableHead>API Key Prefix</TableHead>
                <TableHead>Key Issued</TableHead>
                <TableHead>Created</TableHead>
                <TableHead>Status</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableSkeleton rows={5} cols={7} />
              ) : filteredItems.length ? (
                filteredItems.map((b) => (
                  <TableRow key={b.bankId}>
                    <TableCell className="font-mono text-xs text-slate-500">#{b.bankId}</TableCell>
                    <TableCell>
                      <div className="font-medium text-slate-900">{b.bankName}</div>
                      <div className="text-xs font-mono text-slate-500">{b.bankCode}</div>
                    </TableCell>
                    <TableCell>
                      {b.apiKeyPrefix ? (
                        <Badge variant="outline" className="font-mono">{b.apiKeyPrefix}</Badge>
                      ) : (
                        <span className="text-xs text-slate-400">Not generated</span>
                      )}
                    </TableCell>
                    <TableCell className="text-xs text-slate-500 whitespace-nowrap">
                      {formatDateTime(b.apiKeyCreatedAt)}
                    </TableCell>
                    <TableCell className="text-xs text-slate-500 whitespace-nowrap">
                      {formatDateTime(b.createdAt)}
                    </TableCell>
                    <TableCell>
                      <Badge variant={b.active ? 'success' : 'destructive'} dot>
                        {b.active ? 'Active' : 'Inactive'}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <Button
                          variant="ghost"
                          size="icon"
                          onClick={() => setDetailBank(b)}
                          title="Inspect bank"
                          aria-label={`Inspect bank ${b.bankCode}`}
                        >
                          <Eye className="h-3.5 w-3.5" />
                        </Button>
                        <Button
                          variant="outline"
                          size="xs"
                          onClick={() => (b.apiKeyPrefix ? setRotateTarget(b) : executeGenerateKey(b.bankId))}
                        >
                          <KeyRound className="h-3 w-3" />
                          {b.apiKeyPrefix ? 'Rotate Key' : 'Generate Key'}
                        </Button>
                        <Button
                          variant="ghost"
                          size="icon"
                          className="text-rose-600 hover:bg-rose-50 hover:text-rose-700"
                          onClick={() => setDeleteTarget(b)}
                          aria-label={`Delete bank ${b.bankCode}`}
                        >
                          <Trash2 className="h-4 w-4" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow className="hover:bg-transparent">
                  <TableCell colSpan={7} className="p-0">
                    <EmptyState
                      icon={Building2}
                      title={items.length ? 'No matching banks' : 'No partner banks registered'}
                      description={
                        items.length
                          ? 'Try clearing your search filter.'
                          : 'Click "Register Bank" to onboard your first partner bank.'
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
            itemLabel="banks"
            onPageChange={(p) => loadBanks(p, pageSize)}
            onPageSizeChange={(size) => {
              setPageSize(size)
              loadBanks(0, size)
            }}
          />
        </CardContent>
      </Card>

      <Drawer
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Register Partner Bank"
        description="Onboard a partner bank. Generate an X-API-Key immediately after creation."
        width="max-w-md"
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <div>
            <Label>Bank Code</Label>
            <Input
              required
              maxLength={30}
              value={form.bankCode}
              onChange={(e) => setForm({ ...form, bankCode: e.target.value.toUpperCase() })}
              placeholder="HDFC"
              className="font-mono uppercase"
            />
          </div>
          <div>
            <Label>Bank Name</Label>
            <Input
              required
              value={form.bankName}
              onChange={(e) => setForm({ ...form, bankName: e.target.value })}
              placeholder="HDFC Bank Ltd"
            />
          </div>
          <div className="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)} disabled={submitting}>
              Cancel
            </Button>
            <Button type="submit" disabled={submitting}>
              <Building2 className="h-3.5 w-3.5" />
              {submitting ? 'Registering...' : 'Register Bank'}
            </Button>
          </div>
        </form>
      </Drawer>

      <Drawer
        open={Boolean(detailBank)}
        onClose={() => setDetailBank(null)}
        title={`${detailBank?.bankName || 'Bank'} (#${detailBank?.bankId})`}
        description={detailBank?.bankCode ? `Code: ${detailBank.bankCode}` : undefined}
        width="max-w-md"
      >
        {detailBank && (
          <div className="space-y-4">
            <dl className="grid grid-cols-2 gap-3 rounded-lg border border-slate-200/80 bg-slate-50/60 p-3.5 text-xs">
              <div>
                <dt className="text-slate-400">Status</dt>
                <dd className="mt-1">
                  <Badge variant={detailBank.active ? 'success' : 'destructive'} dot>
                    {detailBank.active ? 'Active' : 'Inactive'}
                  </Badge>
                </dd>
              </div>
              <div>
                <dt className="text-slate-400">API Key Prefix</dt>
                <dd className="mt-1 font-mono text-slate-900">{detailBank.apiKeyPrefix || 'Not generated'}</dd>
              </div>
              <div>
                <dt className="text-slate-400">Key Issued At</dt>
                <dd className="mt-1 text-slate-700">{formatDateTime(detailBank.apiKeyCreatedAt)}</dd>
              </div>
              <div>
                <dt className="text-slate-400">Bank Created</dt>
                <dd className="mt-1 text-slate-700">{formatDateTime(detailBank.createdAt)}</dd>
              </div>
            </dl>
            <JsonInspector data={detailBank} />
          </div>
        )}
      </Drawer>

      <Dialog
        open={Boolean(generatedKeyModal)}
        onClose={() => setGeneratedKeyModal(null)}
        title={`API Key Generated · ${generatedKeyModal?.bankCode}`}
        description="Copy this key now. For security, the full key is only shown once and cannot be retrieved later."
      >
        {generatedKeyModal && (
          <div className="space-y-4">
            <div className="flex items-start gap-2.5 rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
              <ShieldAlert className="h-4 w-4 shrink-0 mt-0.5" />
              <span>Any previous API key for this bank has been immediately invalidated. Only this key is valid.</span>
            </div>

            <div>
              <Label>X-API-Key Secret</Label>
              <div className="flex items-center gap-2">
                <Input readOnly value={generatedKeyModal.apiKey} className="font-mono text-xs bg-slate-50" />
                <Button variant="outline" onClick={() => handleCopy(generatedKeyModal.apiKey)}>
                  {copied ? <Check className="h-4 w-4 text-emerald-600" /> : <Copy className="h-4 w-4" />}
                  {copied ? 'Copied' : 'Copy'}
                </Button>
              </div>
            </div>

            <div className="flex justify-end">
              <Button onClick={() => setGeneratedKeyModal(null)}>Done</Button>
            </div>
          </div>
        )}
      </Dialog>

      <ConfirmDialog
        open={Boolean(rotateTarget)}
        onClose={() => setRotateTarget(null)}
        onConfirm={() => executeGenerateKey(rotateTarget.bankId)}
        loading={actionBusy}
        title={`Rotate API Key for ${rotateTarget?.bankCode}?`}
        description="Rotating this key will immediately revoke the existing API key. Any integration using the old key will fail until updated."
        confirmLabel="Rotate Key"
        variant="warning"
      />

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
        loading={actionBusy}
        title={`Delete Bank ${deleteTarget?.bankCode}?`}
        description={`Are you sure you want to delete ${deleteTarget?.bankName} (#${deleteTarget?.bankId})? This action cannot be undone.`}
        confirmLabel="Delete Bank"
        variant="destructive"
      />
    </div>
  )
}
