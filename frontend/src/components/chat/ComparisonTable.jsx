import { useState } from 'react'
import { Link } from 'react-router-dom'
import { formatArea, formatBhk, formatPrice, formatPricePerSqft } from '../../utils/format'

// Returns the column indexes that hold the best value (lowest or highest).
// Returns nothing when all values are equal, so nothing is highlighted for no reason.
function bestIndexes(values, mode) {
  const finite = values.filter((value) => Number.isFinite(value))
  if (finite.length < 2) return []

  const target = mode === 'min' ? Math.min(...finite) : Math.max(...finite)
  if (finite.every((value) => value === target)) return []

  return values.map((value, index) => (value === target ? index : -1)).filter((index) => index >= 0)
}

function pricePerSqft(property) {
  const price = Number(property.price)
  const area = Number(property.area)
  return area > 0 ? price / area : Infinity
}

function Thumbnail({ property }) {
  const [failed, setFailed] = useState(false)

  if (!property.imageUrl || failed) {
    return (
      <div className="flex h-20 w-full items-center justify-center rounded-lg bg-slate-200 text-2xl">
        🏠
      </div>
    )
  }

  return (
    <img
      src={property.imageUrl}
      alt={property.title}
      loading="lazy"
      className="h-20 w-full rounded-lg object-cover"
      onError={() => setFailed(true)}
    />
  )
}

export default function ComparisonTable({ properties }) {
  const rows = [
    {
      label: 'Price',
      value: (p) => formatPrice(p.price),
      best: bestIndexes(properties.map((p) => Number(p.price)), 'min'),
    },
    {
      label: 'Price per sq ft',
      value: (p) => formatPricePerSqft(p.price, p.area),
      best: bestIndexes(properties.map(pricePerSqft), 'min'),
    },
    {
      label: 'Area',
      value: (p) => formatArea(p.area),
      best: bestIndexes(properties.map((p) => Number(p.area)), 'max'),
    },
    { label: 'Location', value: (p) => `${p.location}, ${p.city}` },
    { label: 'BHK', value: (p) => formatBhk(p.bhk) },
    { label: 'Bathrooms', value: (p) => p.bathrooms },
    { label: 'Type', value: (p) => p.propertyType },
    {
      label: 'Parking',
      value: (p) => (p.parking ? '✅ Yes' : '❌ No'),
      best: bestIndexes(properties.map((p) => (p.parking ? 1 : 0)), 'max'),
    },
    {
      label: 'Amenities',
      value: (p) => (p.amenities?.length ? p.amenities.join(', ') : '—'),
    },
  ]

  return (
    <div className="mt-3 overflow-hidden rounded-2xl bg-white shadow-sm ring-1 ring-slate-200">
      <div className="overflow-x-auto">
        <table className="w-full min-w-[520px] text-left text-sm">
          <thead>
            <tr className="border-b border-slate-200 align-top">
              <th className="w-28 p-3" />
              {properties.map((property) => (
                <th key={property.id} className="p-3 font-medium text-slate-900">
                  <Thumbnail property={property} />
                  <Link
                    to={`/property/${property.id}`}
                    target="_blank"
                    rel="noreferrer"
                    className="mt-2 block text-indigo-700 hover:underline"
                  >
                    {property.title}
                  </Link>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={row.label} className="border-t border-slate-100 align-top">
                <th scope="row" className="p-3 text-xs font-medium uppercase tracking-wide text-slate-500">
                  {row.label}
                </th>
                {properties.map((property, index) => {
                  const isBest = row.best?.includes(index)
                  return (
                    <td
                      key={property.id}
                      className={`p-3 ${
                        isBest ? 'bg-emerald-50 font-semibold text-emerald-700' : 'text-slate-700'
                      }`}
                    >
                      {row.value(property)}
                      {isBest && <span className="ml-1" title="Best value">★</span>}
                    </td>
                  )
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="border-t border-slate-100 bg-slate-50 px-3 py-2 text-xs text-slate-500">
        ★ Best value in each row (lowest price, lowest price per sq ft, largest area, parking available).
      </p>
    </div>
  )
}