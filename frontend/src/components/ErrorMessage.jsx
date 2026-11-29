export default function ErrorMessage({ message, onRetry }) {
  return (
    <div
      className="rounded-xl border border-red-200 bg-red-50 p-4 text-red-700"
      role="alert"
    >
      <p className="font-medium">Something went wrong</p>
      <p className="mt-1 text-sm">{message}</p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="mt-3 rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700"
        >
          Try again
        </button>
      )}
    </div>
  )
}