import { useEffect, useState } from 'react'
import { KeyRound, Copy, Check, Search, Trash2, Building2, ShieldAlert } from 'lucide-react'
import { bankApi } from '../api'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from './ui/Table'
import { Dialog } from './ui/Dialog'

export default function BanksTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 5 })
  const [loading, setLoading] = useState(false)
  const [lookupId, setLookupId] = useState('')
  const [lookupResult, setLookupResult] = useState(null)
  const [generatedKeyModal, setGeneratedKeyModal] = useState(null)
  const [copied, setCopied] = useState(false)
  const [form, setForm] = useState({ bankCode: '', bankName: '' })

  const loadBanks = async (pageNo = 0) => {
    setLoading(true)
    try {
      const data = await bankApi.list(pageNo, 5)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadBanks(0)
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    try {
      const res = await bankApi.create(form)
      notify('success', res.message || 'Bank registered')
      setForm({ bankCode: '', bankName: '' })
      loadBanks(0)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleLookup = async (e) => {
    e.preventDefault()
    if (!lookupId) return
    try {
      const res = await bankApi.getById(lookupId)
      setLookupResult(res.resource)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleGenerateKey = async (bankId) => {
    try {
      const res = await bankApi.generateApiKey(bankId)
      setGeneratedKeyModal(res.resource)
      setCopied(false)
      notify('success', res.message || 'API Key generated')
      loadBanks(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleCopy = async (text) => {
    await navigator.clipboard.writeText(text)
    setCopied(true)
    setTimeout(() => setCopied(false), 2000)
  }

  const handleDelete = async (id) => {
    try {
      const res = await bankApi.remove(id)
      notify('success', res?.message || `Deleted bank ${id}`)
      loadBanks(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <Card className="lg:col-span-4">
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Building2 className="h-4 w-4 text-zinc-500" />
            Register Bank
          </CardTitle>
          <CardDescription>Onboard a partner bank. Generate an API key after creation.</CardDescription>
        </CardHeader>
        <CardContent>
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
            <Button type="submit" className="w-full">
              Register Bank
            </Button>
          </form>
        </CardContent>
      </Card>

      <Card className="lg:col-span-8">
        <CardHeader className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 space-y-0">
          <div>
            <CardTitle>Partner Banks & API Keys</CardTitle>
            <CardDescription>Only one API key is valid per bank at any time. Rotating immediately revokes the previous key.</CardDescription>
          </div>
          <form onSubmit={handleLookup} className="flex items-center gap-2">
            <Input
              type="number"
              min="1"
              placeholder="Bank ID"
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
                <TableHead>Bank</TableHead>
                <TableHead>API Key</TableHead>
                <TableHead>Status</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={5} className="text-center py-8 text-zinc-400">Loading banks...</TableCell>
                </TableRow>
              ) : page.items?.length ? (
                page.items.map((b) => (
                  <TableRow key={b.bankId}>
                    <TableCell className="font-mono text-xs text-zinc-500">#{b.bankId}</TableCell>
                    <TableCell>
                      <div className="font-medium text-zinc-900">{b.bankName}</div>
                      <div className="text-xs font-mono text-zinc-500">{b.bankCode}</div>
                    </TableCell>
                    <TableCell>
                      {b.apiKeyPrefix ? (
                        <div>
                          <Badge variant="outline" className="font-mono">{b.apiKeyPrefix}</Badge>
                        </div>
                      ) : (
                        <span className="text-xs text-zinc-400">Not generated</span>
                      )}
                    </TableCell>
                    <TableCell>
                      <Badge variant={b.active ? 'success' : 'destructive'}>
                        {b.active ? 'Active' : 'Inactive'}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="inline-flex items-center gap-2">
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => handleGenerateKey(b.bankId)}
                        >
                          <KeyRound className="h-3.5 w-3.5" />
                          {b.apiKeyPrefix ? 'Rotate Key' : 'Generate Key'}
                        </Button>
                        <Button
                          variant="ghost"
                          size="icon"
                          className="text-red-600 hover:bg-red-50 hover:text-red-700"
                          onClick={() => handleDelete(b.bankId)}
                        >
                          <Trash2 className="h-4 w-4" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow>
                  <TableCell colSpan={5} className="text-center py-8 text-zinc-400">No banks registered yet.</TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>

          <div className="flex items-center justify-between border-t border-zinc-100 px-5 py-3 text-xs text-zinc-500">
            <span>
              Total <strong className="text-zinc-900">{page.totalItems}</strong> banks · Page {page.currentPage + 1} of {Math.max(page.totalPages, 1)}
            </span>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page.currentPage <= 0} onClick={() => loadBanks(page.currentPage - 1)}>
                Previous
              </Button>
              <Button variant="outline" size="sm" disabled={page.currentPage + 1 >= page.totalPages} onClick={() => loadBanks(page.currentPage + 1)}>
                Next
              </Button>
            </div>
          </div>
        </CardContent>
      </Card>

      <Dialog
        open={Boolean(generatedKeyModal)}
        onClose={() => setGeneratedKeyModal(null)}
        title={`API Key Generated for ${generatedKeyModal?.bankCode}`}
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
                <Input readOnly value={generatedKeyModal.apiKey} className="font-mono text-xs bg-zinc-50" />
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

      <Dialog
        open={Boolean(lookupResult)}
        onClose={() => setLookupResult(null)}
        title={`Bank #${lookupResult?.bankId}`}
      >
        <pre className="rounded-lg bg-zinc-950 p-4 text-xs text-zinc-100 overflow-x-auto">
          {JSON.stringify(lookupResult, null, 2)}
        </pre>
      </Dialog>
    </div>
  )
}
