import PropertyCard from '../PropertyCard'
import ComparisonTable from './ComparisonTable'

export default function MessageBubble({ message, onAsk, canCompare = false, disabled = false }) {
  const isUser = message.role === 'user'
  const properties = message.properties ?? []
  const comparison = message.comparison ?? []

  if (isUser) {
    return (
      <div className="flex justify-end">
        <div className="max-w-[85%] whitespace-pre-wrap rounded-2xl rounded-br-sm bg-indigo-600 px-4 py-2.5 text-sm text-white shadow-sm sm:max-w-[70%]">
          {message.text}
        </div>
      </div>
    )
  }

  return (
    <div className="flex justify-start">
      <div className="w-full max-w-[95%] sm:max-w-[85%]">
        <div className="inline-block whitespace-pre-wrap rounded-2xl rounded-bl-sm bg-white px-4 py-2.5 text-sm text-slate-800 shadow-sm ring-1 ring-slate-200">
          {message.text}
        </div>

        {properties.length > 0 && (
          <div className="mt-3 grid gap-4 sm:grid-cols-2">
            {properties.map((property, index) => (
              <div key={property.id} className="relative">
                <span className="absolute -left-2 -top-2 z-10 rounded-full bg-indigo-600 px-2.5 py-1 text-xs font-bold text-white shadow">
                  #{index + 1}
                </span>
                <PropertyCard property={property} newTab />
              </div>
            ))}
          </div>
        )}

        {/* Quick action: only on the newest cards, because #1 and #2 mean the latest search */}
        {canCompare && properties.length >= 2 && (
          <button
            type="button"
            disabled={disabled}
            onClick={() => onAsk('Compare #1 and #2')}
            className="mt-3 rounded-full bg-white px-4 py-1.5 text-sm font-medium text-indigo-700 ring-1 ring-indigo-200 transition hover:bg-indigo-50 disabled:cursor-not-allowed disabled:opacity-50"
          >
            ⚖️ Compare #1 and #2
          </button>
        )}

        {comparison.length >= 2 && <ComparisonTable properties={comparison} />}
      </div>
    </div>
  )
}