import PropertyCard from './PropertyCard'

export default function PropertyList({
  properties,
  emptyMessage = 'No properties found.',
}) {
  if (!properties || properties.length === 0) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-slate-500">
        <p className="text-3xl">🔍</p>
        <p className="mt-2">{emptyMessage}</p>
      </div>
    )
  }

  return (
    <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
      {properties.map((property) => (
        <PropertyCard key={property.id} property={property} />
      ))}
    </div>
  )
}