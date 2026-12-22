import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Button } from './Button'
import { Select } from './Input'

export function Pagination({
  currentPage = 0,
  totalPages = 0,
  totalItems = 0,
  pageSize = 10,
  itemLabel = 'items',
  onPageChange,
  onPageSizeChange
}) {
  const safeTotalPages = Math.max(totalPages, 1)

  return (
    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 border-t border-slate-100 px-5 py-3 text-xs text-slate-500">
      <div className="flex items-center gap-3">
        <span>
          Total <strong className="font-semibold text-slate-900">{totalItems}</strong> {itemLabel} · Page{' '}
          <strong className="font-semibold text-slate-900">{currentPage + 1}</strong> of {safeTotalPages}
        </span>
        {onPageSizeChange && (
          <div className="flex items-center gap-1.5">
            <span>Rows:</span>
            <Select
              value={pageSize}
              onChange={(e) => onPageSizeChange(Number(e.target.value))}
              className="h-7 w-16 px-2 py-0 text-xs"
              aria-label="Rows per page"
            >
              <option value={5}>5</option>
              <option value={10}>10</option>
              <option value={20}>20</option>
            </Select>
          </div>
        )}
      </div>

      <div className="flex items-center gap-2">
        <Button
          variant="outline"
          size="xs"
          disabled={currentPage <= 0}
          onClick={() => onPageChange(currentPage - 1)}
        >
          <ChevronLeft className="h-3.5 w-3.5" />
          Previous
        </Button>
        <Button
          variant="outline"
          size="xs"
          disabled={currentPage + 1 >= totalPages}
          onClick={() => onPageChange(currentPage + 1)}
        >
          Next
          <ChevronRight className="h-3.5 w-3.5" />
        </Button>
      </div>
    </div>
  )
}
