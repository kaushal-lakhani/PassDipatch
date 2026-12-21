import { useEffect, useState } from 'react'
import { Package, Search, Trash2, Save } from 'lucide-react'
import { productApi } from '../api'
import { PRODUCT_TYPES } from '../constants'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './ui/Card'
import { Input, Label, Select } from './ui/Input'
import { Button } from './ui/Button'
import { Badge } from './ui/Badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from './ui/Table'
import { Dialog } from './ui/Dialog'

export default function ProductsTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 5 })
  const [loading, setLoading] = useState(false)
  const [lookupId, setLookupId] = useState('')
  const [lookupResult, setLookupResult] = useState(null)
  const [stockDrafts, setStockDrafts] = useState({})

  const [form, setForm] = useState({
    productCode: '',
    name: '',
    productType: PRODUCT_TYPES[0],
    stockQuantity: 0
  })

  const loadProducts = async (pageNo = 0) => {
    setLoading(true)
    try {
      const data = await productApi.list(pageNo, 5)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadProducts(0)
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    try {
      const res = await productApi.create({
        ...form,
        stockQuantity: Number(form.stockQuantity) || 0
      })
      notify('success', res.message || 'Product created')
      setForm({ productCode: '', name: '', productType: PRODUCT_TYPES[0], stockQuantity: 0 })
      loadProducts(0)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleLookup = async (e) => {
    e.preventDefault()
    if (!lookupId) return
    try {
      const res = await productApi.getById(lookupId)
      setLookupResult(res.resource)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleUpdateStock = async (id, currentStock) => {
    const val = stockDrafts[id] !== undefined ? Number(stockDrafts[id]) : currentStock
    try {
      const res = await productApi.updateStock(id, val)
      notify('success', res.message || 'Stock updated')
      loadProducts(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleDelete = async (id) => {
    try {
      const res = await productApi.remove(id)
      notify('success', res?.message || `Deleted product ${id}`)
      loadProducts(page.currentPage)
    } catch (err) {
      notify('error', err.message)
    }
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      <Card className="lg:col-span-4">
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Package className="h-4 w-4 text-zinc-500" />
            Add Inventory Product
          </CardTitle>
          <CardDescription>Maintain stock for passbooks, credit cards, debit cards, and chequebooks.</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleCreate} className="space-y-4">
            <div>
              <Label>Product Code</Label>
              <Input
                required
                maxLength={50}
                value={form.productCode}
                onChange={(e) => setForm({ ...form, productCode: e.target.value.toUpperCase() })}
                placeholder="PB-001"
                className="font-mono uppercase"
              />
            </div>
            <div>
              <Label>Name</Label>
              <Input
                required
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                placeholder="Standard Savings Passbook"
              />
            </div>
            <div>
              <Label>Product Type</Label>
              <Select value={form.productType} onChange={(e) => setForm({ ...form, productType: e.target.value })}>
                {PRODUCT_TYPES.map((pt) => <option key={pt} value={pt}>{pt}</option>)}
              </Select>
            </div>
            <div>
              <Label>Initial Stock Quantity</Label>
              <Input
                type="number"
                min="0"
                required
                value={form.stockQuantity}
                onChange={(e) => setForm({ ...form, stockQuantity: e.target.value })}
              />
            </div>
            <Button type="submit" className="w-full">Create Product</Button>
          </form>
        </CardContent>
      </Card>

      <Card className="lg:col-span-8">
        <CardHeader className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 space-y-0">
          <div>
            <CardTitle>Products & Stock</CardTitle>
            <CardDescription>Stock is automatically decremented on dispatch and restored on failure/cancellation.</CardDescription>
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
                <TableHead>Product</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Stock</TableHead>
                <TableHead className="text-right">Action</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={5} className="text-center py-8 text-zinc-400">Loading products...</TableCell>
                </TableRow>
              ) : page.items?.length ? (
                page.items.map((p) => (
                  <TableRow key={p.productId}>
                    <TableCell className="font-mono text-xs text-zinc-500">#{p.productId}</TableCell>
                    <TableCell>
                      <div className="font-medium text-zinc-900">{p.name}</div>
                      <div className="text-xs font-mono text-zinc-500">{p.productCode}</div>
                    </TableCell>
                    <TableCell><Badge variant="secondary">{p.productType}</Badge></TableCell>
                    <TableCell>
                      <div className="flex items-center gap-2">
                        <Input
                          type="number"
                          min="0"
                          className="w-20 h-8 text-xs font-mono tabular-nums"
                          value={stockDrafts[p.productId] ?? p.stockQuantity}
                          onChange={(e) => setStockDrafts({ ...stockDrafts, [p.productId]: e.target.value })}
                        />
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() => handleUpdateStock(p.productId, p.stockQuantity)}
                        >
                          <Save className="h-3.5 w-3.5" />
                          Save
                        </Button>
                        {p.stockQuantity === 0 && <Badge variant="destructive">Out</Badge>}
                      </div>
                    </TableCell>
                    <TableCell className="text-right">
                      <Button
                        variant="ghost"
                        size="icon"
                        className="text-red-600 hover:bg-red-50 hover:text-red-700"
                        onClick={() => handleDelete(p.productId)}
                      >
                        <Trash2 className="h-4 w-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))
              ) : (
                <TableRow>
                  <TableCell colSpan={5} className="text-center py-8 text-zinc-400">No products found.</TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>

          <div className="flex items-center justify-between border-t border-zinc-100 px-5 py-3 text-xs text-zinc-500">
            <span>
              Total <strong className="text-zinc-900">{page.totalItems}</strong> products · Page {page.currentPage + 1} of {Math.max(page.totalPages, 1)}
            </span>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page.currentPage <= 0} onClick={() => loadProducts(page.currentPage - 1)}>
                Previous
              </Button>
              <Button variant="outline" size="sm" disabled={page.currentPage + 1 >= page.totalPages} onClick={() => loadProducts(page.currentPage + 1)}>
                Next
              </Button>
            </div>
          </div>
        </CardContent>
      </Card>

      <Dialog
        open={Boolean(lookupResult)}
        onClose={() => setLookupResult(null)}
        title={`Product #${lookupResult?.productId}`}
      >
        <pre className="rounded-lg bg-zinc-950 p-4 text-xs text-zinc-100 overflow-x-auto">
          {JSON.stringify(lookupResult, null, 2)}
        </pre>
      </Dialog>
    </div>
  )
}
