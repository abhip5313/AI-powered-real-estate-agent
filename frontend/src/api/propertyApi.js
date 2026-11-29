import client from './client'

// Keeps only filters that really have a value
function cleanFilters(filters) {
  const cleaned = {}

  Object.entries(filters).forEach(([key, value]) => {
    if (value === undefined || value === null) return
    if (typeof value === 'string' && value.trim() === '') return
    if (typeof value === 'number' && Number.isNaN(value)) return
    if (Array.isArray(value) && value.length === 0) return
    cleaned[key] = typeof value === 'string' ? value.trim() : value
  })

  return cleaned
}

// GET /api/properties?page=0&size=10
export async function fetchProperties(page = 0, size = 10) {
  const { data } = await client.get('/api/properties', { params: { page, size } })
  return data
}

// GET /api/properties/{id}
export async function fetchPropertyById(id) {
  const { data } = await client.get(`/api/properties/${id}`)
  return data
}

// POST /api/properties/search
export async function searchProperties(filters = {}) {
  const { data } = await client.post('/api/properties/search', cleanFilters(filters))
  return data
}