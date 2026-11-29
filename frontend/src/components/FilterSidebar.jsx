import { useState } from 'react'
import { AMENITY_OPTIONS } from '../utils/searchParams'
import { formatPrice } from '../utils/format'

const PRICE_VALUES = [
  1000000, 2000000, 3000000, 4000000, 5000000, 7000000, 10000000, 15000000, 20000000,
  50000000,
]
const BHK_VALUES = [1, 2, 3, 4, 5]
const BATHROOM_VALUES = [1, 2, 3, 4]
const TYPE_OPTIONS = ['Apartment', 'House']

// Makes sure a value that came from the URL is selectable in its dropdown
function optionsWithCurrent(values, current) {
  if (current === '' || values.includes(current)) return values
  return [...values, current].sort((a, b) => a - b)
}

const fieldClass =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200'
const labelClass = 'mb-1 block text-sm font-medium text-slate-700'

export default function FilterSidebar({ initialFilters, onApply, onClear }) {
  const [minPrice, setMinPrice] = useState(String(initialFilters.minPrice))
  const [maxPrice, setMaxPrice] = useState(String(initialFilters.maxPrice))
  const [bhk, setBhk] = useState(String(initialFilters.bhk))
  const [bathrooms, setBathrooms] = useState(String(initialFilters.bathrooms))
  const [propertyType, setPropertyType] = useState(initialFilters.propertyType)
  const [parking, setParking] = useState(initialFilters.parking)
  const [amenities, setAmenities] = useState(initialFilters.amenities)
  const [error, setError] = useState('')

  const toggleAmenity = (name) => {
    setAmenities((current) =>
      current.includes(name) ? current.filter((item) => item !== name) : [...current, name],
    )
  }

  const handleSubmit = (event) => {
    event.preventDefault()

    if (minPrice && maxPrice && Number(minPrice) > Number(maxPrice)) {
      setError('Minimum price cannot be greater than maximum price.')
      return
    }
    setError('')

    onApply({
      minPrice: minPrice ? Number(minPrice) : '',
      maxPrice: maxPrice ? Number(maxPrice) : '',
      bhk: bhk ? Number(bhk) : '',
      bathrooms: bathrooms ? Number(bathrooms) : '',
      propertyType,
      parking,
      amenities,
    })
  }

  const minOptions = optionsWithCurrent(PRICE_VALUES, minPrice ? Number(minPrice) : '')
  const maxOptions = optionsWithCurrent(PRICE_VALUES, maxPrice ? Number(maxPrice) : '')
  const bhkOptions = optionsWithCurrent(BHK_VALUES, bhk ? Number(bhk) : '')
  const bathroomOptions = optionsWithCurrent(BATHROOM_VALUES, bathrooms ? Number(bathrooms) : '')

  return (
    <form
      onSubmit={handleSubmit}
      className="space-y-5 rounded-2xl bg-white p-5 shadow-sm ring-1 ring-slate-200"
    >
      <h2 className="text-lg font-bold">Filters</h2>

      <div>
        <label htmlFor="filter-min-price" className={labelClass}>
          Minimum price
        </label>
        <select
          id="filter-min-price"
          value={minPrice}
          onChange={(event) => setMinPrice(event.target.value)}
          className={fieldClass}
        >
          <option value="">No minimum</option>
          {minOptions.map((value) => (
            <option key={value} value={value}>
              {formatPrice(value)}
            </option>
          ))}
        </select>
      </div>

      <div>
        <label htmlFor="filter-max-price" className={labelClass}>
          Maximum price
        </label>
        <select
          id="filter-max-price"
          value={maxPrice}
          onChange={(event) => setMaxPrice(event.target.value)}
          className={fieldClass}
        >
          <option value="">No maximum</option>
          {maxOptions.map((value) => (
            <option key={value} value={value}>
              {formatPrice(value)}
            </option>
          ))}
        </select>
      </div>

      <div className="grid grid-cols-2 gap-3">
        <div>
          <label htmlFor="filter-bhk" className={labelClass}>
            BHK
          </label>
          <select
            id="filter-bhk"
            value={bhk}
            onChange={(event) => setBhk(event.target.value)}
            className={fieldClass}
          >
            <option value="">Any</option>
            {bhkOptions.map((value) => (
              <option key={value} value={value}>
                {value} BHK
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="filter-bathrooms" className={labelClass}>
            Bathrooms
          </label>
          <select
            id="filter-bathrooms"
            value={bathrooms}
            onChange={(event) => setBathrooms(event.target.value)}
            className={fieldClass}
          >
            <option value="">Any</option>
            {bathroomOptions.map((value) => (
              <option key={value} value={value}>
                {value}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div>
        <label htmlFor="filter-type" className={labelClass}>
          Property type
        </label>
        <select
          id="filter-type"
          value={propertyType}
          onChange={(event) => setPropertyType(event.target.value)}
          className={fieldClass}
        >
          <option value="">Any type</option>
          {TYPE_OPTIONS.map((type) => (
            <option key={type} value={type}>
              {type}
            </option>
          ))}
        </select>
      </div>

      <label className="flex items-center gap-2 text-sm font-medium text-slate-700">
        <input
          type="checkbox"
          checked={parking}
          onChange={(event) => setParking(event.target.checked)}
          className="h-4 w-4 rounded border-slate-300 text-indigo-600"
        />
        Parking required
      </label>

      <fieldset>
        <legend className={labelClass}>Amenities (must have all selected)</legend>
        <div className="space-y-1.5">
          {AMENITY_OPTIONS.map((name) => (
            <label key={name} className="flex items-center gap-2 text-sm text-slate-600">
              <input
                type="checkbox"
                checked={amenities.includes(name)}
                onChange={() => toggleAmenity(name)}
                className="h-4 w-4 rounded border-slate-300 text-indigo-600"
              />
              {name}
            </label>
          ))}
        </div>
      </fieldset>

      {error && (
        <p className="rounded-lg bg-red-50 p-2 text-sm text-red-700" role="alert">
          {error}
        </p>
      )}

      <div className="flex gap-2">
        <button
          type="submit"
          className="flex-1 rounded-lg bg-indigo-600 px-4 py-2.5 font-semibold text-white hover:bg-indigo-700"
        >
          Apply filters
        </button>
        <button
          type="button"
          onClick={onClear}
          className="rounded-lg border border-slate-300 px-4 py-2.5 font-medium text-slate-600 hover:bg-slate-50"
        >
          Clear
        </button>
      </div>
    </form>
  )
}