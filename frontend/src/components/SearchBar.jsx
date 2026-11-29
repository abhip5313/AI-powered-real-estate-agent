import { useState } from 'react'

const BHK_OPTIONS = [
  { value: '', label: 'Any BHK' },
  { value: '1', label: '1 BHK' },
  { value: '2', label: '2 BHK' },
  { value: '3', label: '3 BHK' },
  { value: '4', label: '4 BHK' },
]

const BUDGET_OPTIONS = [
  { value: '', label: 'Any budget' },
  { value: '3000000', label: 'Up to ₹30 L' },
  { value: '5000000', label: 'Up to ₹50 L' },
  { value: '7000000', label: 'Up to ₹70 L' },
  { value: '10000000', label: 'Up to ₹1 Cr' },
  { value: '20000000', label: 'Up to ₹2 Cr' },
]

const fieldClass =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-slate-800 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200'

export default function SearchBar({
  initialValues = {},
  onSearch,
  showFilters = true,
  buttonLabel = 'Search',
}) {
  const [location, setLocation] = useState(initialValues.location ?? '')
  const [bhk, setBhk] = useState(initialValues.bhk ? String(initialValues.bhk) : '')
  const [maxPrice, setMaxPrice] = useState(
    initialValues.maxPrice ? String(initialValues.maxPrice) : '',
  )

  const handleSubmit = (event) => {
    event.preventDefault()
    onSearch({
      location: location.trim(),
      bhk: bhk ? Number(bhk) : '',
      maxPrice: maxPrice ? Number(maxPrice) : '',
    })
  }

  return (
    <form
      onSubmit={handleSubmit}
      className={`grid gap-3 ${
        showFilters ? 'md:grid-cols-[2fr_1fr_1fr_auto]' : 'sm:grid-cols-[1fr_auto]'
      }`}
    >
      <input
        type="text"
        value={location}
        onChange={(event) => setLocation(event.target.value)}
        placeholder="Search by locality, e.g. Baner"
        aria-label="Locality"
        maxLength={150}
        className={fieldClass}
      />

      {showFilters && (
        <>
          <select
            value={bhk}
            onChange={(event) => setBhk(event.target.value)}
            aria-label="BHK"
            className={fieldClass}
          >
            {BHK_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>

          <select
            value={maxPrice}
            onChange={(event) => setMaxPrice(event.target.value)}
            aria-label="Maximum budget"
            className={fieldClass}
          >
            {BUDGET_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </>
      )}

      <button
        type="submit"
        className="rounded-lg bg-indigo-600 px-6 py-2.5 font-semibold text-white hover:bg-indigo-700"
      >
        {buttonLabel}
      </button>
    </form>
  )
}