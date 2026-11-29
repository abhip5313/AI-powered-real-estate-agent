export default function Pagination({ page, totalPages, onPageChange }) {
  if (totalPages <= 1) return null

  // Show at most 5 page numbers around the current page
  const start = Math.max(0, Math.min(page - 2, totalPages - 5))
  const end = Math.min(totalPages, start + 5)
  const pages = []
  for (let index = start; index < end; index++) {
    pages.push(index)
  }

  const buttonClass =
    'rounded-lg border px-3 py-2 text-sm font-medium disabled:cursor-not-allowed disabled:opacity-40'

  return (
    <nav className="mt-8 flex flex-wrap items-center justify-center gap-2" aria-label="Pagination">
      <button
        type="button"
        className={`${buttonClass} border-slate-300 bg-white text-slate-700 hover:bg-slate-50`}
        disabled={page === 0}
        onClick={() => onPageChange(page - 1)}
      >
        ← Previous
      </button>

      {pages.map((index) => (
        <button
          key={index}
          type="button"
          aria-current={index === page ? 'page' : undefined}
          className={`${buttonClass} ${
            index === page
              ? 'border-indigo-600 bg-indigo-600 text-white'
              : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
          }`}
          onClick={() => onPageChange(index)}
        >
          {index + 1}
        </button>
      ))}

      <button
        type="button"
        className={`${buttonClass} border-slate-300 bg-white text-slate-700 hover:bg-slate-50`}
        disabled={page >= totalPages - 1}
        onClick={() => onPageChange(page + 1)}
      >
        Next →
      </button>
    </nav>
  )
}