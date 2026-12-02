/**
 * Consistent server-paged table footer preserving 0-indexed page contracts.
 */
export function PaginationBar({ page, totalElements, pageSize = 20, onPageChange }) {
  const totalPages = Math.max(1, Math.ceil((totalElements || 0) / pageSize));

  return (
    <div className="pagination-bar">
      <span className="muted tabular-nums">
        Page {page + 1} of {totalPages}
        {typeof totalElements === 'number' ? ` (${totalElements} total)` : ''}
      </span>
      <div className="row-actions">
        <button
          type="button"
          className="btn btn-secondary btn-sm"
          disabled={page === 0}
          onClick={() => onPageChange(Math.max(0, page - 1))}
        >
          Previous
        </button>
        <button
          type="button"
          className="btn btn-secondary btn-sm"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next
        </button>
      </div>
    </div>
  );
}
