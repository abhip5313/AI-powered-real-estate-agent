export const AMENITY_OPTIONS = [
  'Gym',
  'Swimming Pool',
  'Clubhouse',
  "Children's Play Area",
  '24x7 Security',
  'Power Backup',
  'Lift',
  'Garden',
  'Jogging Track',
  'CCTV Surveillance',
]

export const PAGE_SIZE = 9

// Reads a number from the URL, or returns '' if it is missing or invalid
function readNumber(searchParams, key) {
  const raw = searchParams.get(key)
  if (raw === null || raw.trim() === '') return ''
  const value = Number(raw)
  return Number.isFinite(value) ? value : ''
}

// URL -> filters object
export function paramsToFilters(searchParams) {
  const amenitiesRaw = searchParams.get('amenities')
  const page = readNumber(searchParams, 'page')

  return {
    location: searchParams.get('location') ?? '',
    minPrice: readNumber(searchParams, 'minPrice'),
    maxPrice: readNumber(searchParams, 'maxPrice'),
    bhk: readNumber(searchParams, 'bhk'),
    bathrooms: readNumber(searchParams, 'bathrooms'),
    propertyType: searchParams.get('propertyType') ?? '',
    parking: searchParams.get('parking') === 'true',
    amenities: amenitiesRaw ? amenitiesRaw.split(',').filter(Boolean) : [],
    page: page === '' ? 0 : Math.max(0, Math.floor(page)),
  }
}

// filters object -> URL (empty values are left out to keep URLs short)
export function filtersToParams(filters) {
  const params = new URLSearchParams()

  if (filters.location) params.set('location', filters.location)
  if (filters.minPrice !== '') params.set('minPrice', filters.minPrice)
  if (filters.maxPrice !== '') params.set('maxPrice', filters.maxPrice)
  if (filters.bhk !== '') params.set('bhk', filters.bhk)
  if (filters.bathrooms !== '') params.set('bathrooms', filters.bathrooms)
  if (filters.propertyType) params.set('propertyType', filters.propertyType)
  if (filters.parking) params.set('parking', 'true')
  if (filters.amenities.length > 0) params.set('amenities', filters.amenities.join(','))
  if (filters.page > 0) params.set('page', filters.page)

  return params
}

// filters object -> JSON body for POST /api/properties/search
export function filtersToRequest(filters) {
  return {
    location: filters.location,
    minPrice: filters.minPrice,
    maxPrice: filters.maxPrice,
    bhk: filters.bhk,
    bathrooms: filters.bathrooms,
    propertyType: filters.propertyType,
    // Only send parking when it is required; leaving it out means "don't filter"
    parking: filters.parking ? true : undefined,
    amenities: filters.amenities,
    page: filters.page,
    size: PAGE_SIZE,
  }
}