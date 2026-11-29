import { useState } from 'react'
import { Link } from 'react-router-dom'
import { formatArea, formatBhk, formatPrice, formatPricePerSqft } from '../utils/format'

function Fact({ label, value }) {
  return (
    <div className="rounded-xl bg-slate-50 p-4">
      <p className="text-xs uppercase tracking-wide text-slate-500">{label}</p>
      <p className="mt-1 font-semibold text-slate-900">{value}</p>
    </div>
  )
}

export default function PropertyDetails({ property }) {
  const [imageFailed, setImageFailed] = useState(false)
  const amenities = property.amenities ?? []

  return (
    <div className="grid gap-8 lg:grid-cols-[3fr_2fr]">
      {/* Left: image, description, amenities */}
      <div className="space-y-8">
        <div className="overflow-hidden rounded-2xl bg-slate-200">
          {property.imageUrl && !imageFailed ? (
            <img
              src={property.imageUrl}
              alt={property.title}
              className="aspect-[4/3] w-full object-cover"
              onError={() => setImageFailed(true)}
            />
          ) : (
            <div className="flex aspect-[4/3] w-full items-center justify-center bg-gradient-to-br from-slate-200 to-slate-300 text-7xl">
              🏠
            </div>
          )}
        </div>

        <section>
          <h2 className="text-xl font-bold">About this property</h2>
          <p className="mt-2 leading-relaxed text-slate-600">
            {property.description || 'No description available.'}
          </p>
        </section>

        <section>
          <h2 className="text-xl font-bold">Amenities</h2>
          {amenities.length > 0 ? (
            <ul className="mt-3 grid gap-2 sm:grid-cols-2">
              {amenities.map((amenity) => (
                <li
                  key={amenity}
                  className="flex items-center gap-2 rounded-lg bg-white px-3 py-2 text-sm text-slate-700 ring-1 ring-slate-200"
                >
                  <span className="text-emerald-600">✓</span>
                  {amenity}
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-2 text-slate-500">No amenities listed.</p>
          )}
        </section>
      </div>

      {/* Right: price and key facts */}
      <aside className="space-y-5 self-start rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-200 lg:sticky lg:top-24">
        <div>
          <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">
            {property.propertyType}
          </span>
          <h1 className="mt-3 text-2xl font-bold text-slate-900">{property.title}</h1>
          <p className="mt-1 text-slate-500">
            📍 {property.location}, {property.city}
          </p>
        </div>

        <div>
          <p className="text-3xl font-bold text-indigo-600">{formatPrice(property.price)}</p>
          <p className="text-sm text-slate-500">
            {formatPricePerSqft(property.price, property.area)}
          </p>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <Fact label="Configuration" value={formatBhk(property.bhk)} />
          <Fact label="Bedrooms" value={property.bedrooms} />
          <Fact label="Bathrooms" value={property.bathrooms} />
          <Fact label="Area" value={formatArea(property.area)} />
          <Fact label="Parking" value={property.parking ? '🚗 Available' : 'Not available'} />
          <Fact label="Type" value={property.propertyType} />
        </div>

        <Link
          to="/chat"
          className="block rounded-lg bg-indigo-600 px-4 py-3 text-center font-semibold text-white hover:bg-indigo-700"
        >
          💬 Ask the AI assistant
        </Link>

        <p className="text-xs leading-relaxed text-slate-400">
          Demo data: price, size and locality come from a public dataset. Parking, amenities,
          photos and descriptions are illustrative.
        </p>
      </aside>
    </div>
  )
}