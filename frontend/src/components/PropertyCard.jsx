import { useState } from 'react'
import { Link } from 'react-router-dom'
import { formatArea, formatBhk, formatPrice } from '../utils/format'

export default function PropertyCard({ property, newTab = false }) {
  const [imageFailed, setImageFailed] = useState(false)

  const amenities = property.amenities ?? []
  const shownAmenities = amenities.slice(0, 3)
  const extraCount = amenities.length - shownAmenities.length

  return (
    <article className="overflow-hidden rounded-2xl bg-white shadow-sm ring-1 ring-slate-200 transition hover:shadow-lg">
      <Link
        to={`/property/${property.id}`}
        className="block"
        {...(newTab ? { target: '_blank', rel: 'noreferrer' } : {})}
      >
        <div className="relative aspect-[4/3] bg-slate-200">
          {property.imageUrl && !imageFailed ? (
            <img
              src={property.imageUrl}
              alt={property.title}
              loading="lazy"
              className="h-full w-full object-cover"
              onError={() => setImageFailed(true)}
            />
          ) : (
            <div className="flex h-full w-full items-center justify-center bg-gradient-to-br from-slate-200 to-slate-300 text-5xl">
              🏠
            </div>
          )}

          <span className="absolute left-3 top-3 rounded-full bg-white/95 px-3 py-1 text-xs font-semibold text-indigo-700">
            {property.propertyType}
          </span>
          {property.parking && (
            <span className="absolute right-3 top-3 rounded-full bg-emerald-600 px-3 py-1 text-xs font-semibold text-white">
              🚗 Parking
            </span>
          )}
        </div>

        <div className="p-4">
          <p className="text-xl font-bold text-slate-900">{formatPrice(property.price)}</p>
          <h3 className="mt-1 truncate font-medium text-slate-800" title={property.title}>
            {property.title}
          </h3>
          <p className="mt-0.5 text-sm text-slate-500">
            📍 {property.location}, {property.city}
          </p>

          <p className="mt-3 text-sm text-slate-600">
            {formatBhk(property.bhk)} · {property.bathrooms} Bath · {formatArea(property.area)}
          </p>

          {shownAmenities.length > 0 && (
            <div className="mt-3 flex flex-wrap gap-1.5">
              {shownAmenities.map((amenity) => (
                <span
                  key={amenity}
                  className="rounded-full bg-slate-100 px-2.5 py-1 text-xs text-slate-600"
                >
                  {amenity}
                </span>
              ))}
              {extraCount > 0 && (
                <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs text-slate-500">
                  +{extraCount}
                </span>
              )}
            </div>
          )}
        </div>
      </Link>
    </article>
  )
}