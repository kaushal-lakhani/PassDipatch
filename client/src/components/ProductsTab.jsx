import { useEffect, useMemo, useState } from 'react'
import { Package, Search, Trash2, Save, RefreshCw, Eye, Plus } from 'lucide-react'
import { productApi } from '../api'
import { PRODUCT_TYPES } from '../constants'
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

function stockBadge(qty) {
  if (qty <= 0) return <Badge variant="destructive" dot>Out of stock</Badge>
  if (qty < 10) return <Badge variant="warning" dot>Low stock</Badge>
  return <Badge variant="success" dot>In stock</Badge>
}

export default function ProductsTab({ notify }) {
  const [page, setPage] = useState({ items: [], totalItems: 0, totalPages: 0, currentPage: 0, pageSize: 10 })
  const [pageSize, setPageSize] = useState(10)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [savingId, setSavingId] = useState(null)
  const [lookupId, setLookupId] = useState('')
  const [searchQuery, setSearchQuery] = useState('')
  const [detailProduct, setDetailProduct] = useState(null)
  const [deleteTarget, setDeleteTarget] = useState(null)
  const [deleting, setDeleting] = useState(false)
  const [stockDrafts, setStockDrafts] = useState({})

  const [form, setForm] = useState({
    productCode: '',
    name: '',
    productType: PRODUCT_TYPES[0],
    stockQuantity: 0
  })

  const loadProducts = async (pageNo = 0, size = pageSize) => {
    setLoading(true)
    try {
      const data = await productApi.list(pageNo, size)
      setPage(data)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadProducts(0, pageSize)
  }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      const res = await productApi.create({
        ...form,
        stockQuantity: Number(form.stockQuantity) || 0
      })
      notify('success', res.message || 'Product created')
      setForm({ productCode: '', name: '', productType: PRODUCT_TYPES[0], stockQuantity: 0 })
      setCreateOpen(false)
      loadProducts(0, pageSize)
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
      const res = await productApi.getById(lookupId)
      setDetailProduct(res.resource)
    } catch (err) {
      notify('error', err.message)
    }
  }

  const handleUpdateStock = async (id, currentStock) => {
    const val = stockDrafts[id] !== undefined ? Number(stockDrafts[id]) : currentStock
    setSavingId(id)
    try {
      const res = await productApi.updateStock(id, val)
      notify('success', res.message || 'Stock updated')
      setStockDrafts((prev) => {
        const next = { ...prev }
        delete next[id]
        return next
      })
      loadProducts(page.currentPage, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setSavingId(null)
    }
  }

  const confirmDelete = async () => {
    if (!deleteTarget) return
    setDeleting(true)
    try {
      const res = await productApi.remove(deleteTarget.productId)
      notify('success', res?.message || `Deleted product ${deleteTarget.productCode}`)
      setDeleteTarget(null)
      if (detailProduct?.productId === deleteTarget.productId) setDetailProduct(null)
      loadProducts(page.currentPage, pageSize)
    } catch (err) {
      notify('error', err.message)
    } finally {
      setDeleting(false)
    }
  }

  const items = page.items || []
  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    if (!q) return items
    return items.filter(
      (p) =>
        String(p.productId).includes(q) ||
        (p.productCode || '').toLowerCase().includes(q) ||
        (p.name || '').toLowerCase().includes(q) ||
        (p.productType || '').toLowerCase().includes(q)
    )
  }, [items, searchQuery])

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="space-y-4">
          <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
            <div>
              <CardTitle>Products &amp; Stock</CardTitle>
              <CardDescription>
                Stock is automatically decremented on dispatch and restored on failure or cancellation.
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
              <Button type="button" variant="outline" size="sm" onClick={() => loadProducts(page.currentPage, pageSize)}>
                <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
                Refresh
              </Button>
              <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
                <Plus className="h-3.5 w-3.5" />
                Add Product
              </Button>
            </div>
          </div>

          <div className="relative w-full sm:w-72">
            <Search className="h-3.5 w-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <Input
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Filter by code, name, or type..."
              className="h-8 pl-8 text-xs"
            />
          </div>
        </CardHeader>

        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>ID</TableHead>
                <TableHead>Product</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Stock Level</TableHead>
                <TableHead>Updated</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableSkeleton rows={5} cols={6} />
              ) : filteredItems.length ? (
                filteredItems.map((p) => {
                  const draftVal = stockDrafts[p.productId]
                  const isDirty = draftVal !== undefined && Number(draftVal) !== p.stockQuantity
                  return (
                    <TableRow key={p.productId}>
                      <TableCell className="font-mono text-xs text-slate-500">#{p.productId}</TableCell>
                      <TableCell>
                        <div className="font-medium text-slate-900">{p.name}</div>
                        <div className="text-xs font-mono text-slate-500">{p.productCode}</div>
                      </TableCell>
                      <TableCell><Badge variant="secondary">{formatEnum(p.productType)}</Badge></TableCell>
                      <TableCell>
                        <div className="flex items-center gap-2">
                          <Input
                            type="number"
                            min="0"
                            className="w-20 h-8 text-xs font-mono tabular-nums"
                            value={draftVal ?? p.stockQuantity}
                            onChange={(e) => setStockDrafts({ ...stockDrafts, [p.productId]: e.target.value })}
                          />
                          <Button
                            type="button"
                            variant={isDirty ? 'default' : 'outline'}
                            size="xs"
                            disabled={!isDirty || savingId === p.productId}
                            onClick={() => handleUpdateStock(p.productId, p.stockQuantity)}
                          >
                            <Save className="h-3 w-3" />
                            {savingId === p.productId ? 'Saving...' : 'Save'}
                          </Button>
                          {stockBadge(p.stockQuantity)}
                        </div>
                      </TableCell>
                      <TableCell className="text-xs text-slate-500 whitespace-nowrap">
                        {formatDateTime(p.updatedAt)}
                      </TableCell>
                      <TableCell className="text-right">
                        <div className="inline-flex items-center gap-1">
                          <Button
                            variant="outline"
                            size="xs"
                            onClick={() => setDetailProduct(p)}
                          >
                            <Eye className="h-3 w-3" />
                            Inspect
                          </Button>
                          <Button
                            variant="ghost"
                            size="icon"
                            className="text-rose-600 hover:bg-rose-50 hover:text-rose-700"
                            onClick={() => setDeleteTarget(p)}
                            aria-label={`Delete ${p.productCode}`}
                          >
                            <Trash2 className="h-4 w-4" />
                          </Button>
                        </div>
                      </TableCell>
                    </TableRow>
                  )
                })
              ) : (
                <TableRow className="hover:bg-transparent">
                  <TableCell colSpan={6} className="p-0">
                    <EmptyState
                      icon={Package}
                      title={items.length ? 'No matching products' : 'No products in inventory'}
                      description={
                        items.length
                          ? 'Try clearing your search filter.'
                          : 'Click "Add Product" to create a passbook, card, or chequebook SKU.'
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
            itemLabel="products"
            onPageChange={(p) => loadProducts(p, pageSize)}
            onPageSizeChange={(size) => {
              setPageSize(size)
              loadProducts(0, size)
            }}
          />
        </CardContent>
      </Card>

      <Drawer
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Add Inventory Product"
        description="Maintain stock for passbooks, credit cards, debit cards, and chequebooks."
        width="max-w-md"
      >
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
              {PRODUCT_TYPES.map((pt) => <option key={pt} value={pt}>{formatEnum(pt)}</option>)}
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
          <div className="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)} disabled={submitting}>
              Cancel
            </Button>
            <Button type="submit" disabled={submitting}>
              <Package className="h-3.5 w-3.5" />
              {submitting ? 'Creating...' : 'Create Product'}
            </Button>
          </div>
        </form>
      </Drawer>

      <Drawer
        open={Boolean(detailProduct)}
        onClose={() => setDetailProduct(null)}
        title={`${detailProduct?.name || 'Product'} (#${detailProduct?.productId})`}
        description={detailProduct?.productCode ? `SKU: ${detailProduct.productCode}` : undefined}
        width="max-w-md"
      >
        {detailProduct && (
          <div className="space-y-4">
            <dl className="grid grid-cols-2 gap-3 rounded-lg border border-slate-200/80 bg-slate-50/60 p-3.5 text-xs">
              <div>
                <dt className="text-slate-400">Product Type</dt>
                <dd className="mt-1"><Badge variant="secondary">{formatEnum(detailProduct.productType)}</Badge></dd>
              </div>
              <div>
                <dt className="text-slate-400">Stock Quantity</dt>
                <dd className="mt-1 flex items-center gap-2 font-mono font-semibold text-slate-900">
                  <span>{detailProduct.stockQuantity}</span>
                  {stockBadge(detailProduct.stockQuantity)}
                </dd>
              </div>
              <div>
                <dt className="text-slate-400">Created</dt>
                <dd className="mt-1 text-slate-700">{formatDateTime(detailProduct.createdAt)}</dd>
              </div>
              <div>
                <dt className="text-slate-400">Last Updated</dt>
                <dd className="mt-1 text-slate-700">{formatDateTime(detailProduct.updatedAt)}</dd>
              </div>
            </dl>
            <JsonInspector data={detailProduct} />
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
        loading={deleting}
        title={`Delete Product ${deleteTarget?.productCode}?`}
        description={`Are you sure you want to delete ${deleteTarget?.name} (#${deleteTarget?.productId})? This action cannot be undone.`}
        confirmLabel="Delete Product"
        variant="destructive"
      />
    </div>
  )
}
