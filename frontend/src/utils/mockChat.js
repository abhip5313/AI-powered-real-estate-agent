import { searchProperties } from '../api/propertyApi'
import { formatPrice } from './format'

const MAX_SHOWN = 6

// Remembers the last search per conversation (for follow-ups like "show cheaper ones")
const memory = new Map()

const AMENITY_PATTERNS = [
  [/\bgym\b/, 'Gym'],
  [/\bpool\b|swimming/, 'Swimming Pool'],
  [/club ?house/, 'Clubhouse'],
  [/play ?area|children/, "Children's Play Area"],
  [/security/, '24x7 Security'],
  [/power backup|\bbackup\b/, 'Power Backup'],
  [/\blift\b|elevator/, 'Lift'],
  [/garden/, 'Garden'],
  [/jogging/, 'Jogging Track'],
  [/cctv/, 'CCTV Surveillance'],
]

const NUM = '(\\d+(?:\\.\\d+)?)'
const UNIT = '(lakhs?|lacs?|crores?|cr|l)'

const delay = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function toRupees(number, unit) {
  const multiplier = unit.startsWith('c') ? 10000000 : 100000
  return Math.round(Number(number) * multiplier)
}

function titleCase(text) {
  return text
    .split(' ')
    .filter(Boolean)
    .map((word) => word[0].toUpperCase() + word.slice(1))
    .join(' ')
}

// "2 bhk in pune under 70 lakhs" -> { city, bhk, maxPrice ... }
function extractFilters(text) {
  const filters = {
    city: undefined,
    location: undefined,
    minPrice: undefined,
    maxPrice: undefined,
    bhk: undefined,
    amenities: [],
    parking: false,
  }

  const bhk = text.match(/(\d)\s*-?\s*bhk/)
  if (bhk) filters.bhk = Number(bhk[1])

  const max = text.match(
    new RegExp(
      `(?:under|below|less than|upto|up to|within|max(?:imum)?|budget of)\\s*(?:₹|rs\\.?|inr)?\\s*${NUM}\\s*${UNIT}\\b`,
    ),
  )
  if (max) filters.maxPrice = toRupees(max[1], max[2])

  const min = text.match(
    new RegExp(
      `(?:above|over|more than|at least|min(?:imum)?)\\s*(?:₹|rs\\.?|inr)?\\s*${NUM}\\s*${UNIT}\\b`,
    ),
  )
  if (min) filters.minPrice = toRupees(min[1], min[2])

  if (/\bpune\b/.test(text)) filters.city = 'Pune'

  // "in Hinjewadi", "near Wakad", "at Pimple Saudagar"
  const place = text.match(
    /\b(?:in|near|at|around)\s+([a-z][a-z .-]*?)(?=\s+(?:under|below|with|above|over|for|having|within|upto|up|less|more|that|which|and)\b|[,.?!]|$)/,
  )
  if (place) {
    const name = place[1].trim()
    if (name && name !== 'pune') filters.location = titleCase(name)
  }

  if (/parking/.test(text)) filters.parking = true

  AMENITY_PATTERNS.forEach(([pattern, amenity]) => {
    if (pattern.test(text)) filters.amenities.push(amenity)
  })

  return filters
}

function hasAnyFilter(filters) {
  return Object.values(filters).some((value) => {
    if (Array.isArray(value)) return value.length > 0
    return value !== undefined && value !== false
  })
}

// Turns filters into a readable sentence part: "2 BHK in Wakad under ₹70 L with Gym"
function describeFilters(filters) {
  const parts = []
  if (filters.bhk) parts.push(`${filters.bhk} BHK`)
  parts.push('properties')
  if (filters.location) parts.push(`in ${filters.location}`)
  else if (filters.city) parts.push(`in ${filters.city}`)
  if (filters.minPrice) parts.push(`above ${formatPrice(filters.minPrice)}`)
  if (filters.maxPrice) parts.push(`under ${formatPrice(filters.maxPrice)}`)
  const extras = [...filters.amenities]
  if (filters.parking) extras.unshift('parking')
  if (extras.length > 0) parts.push(`with ${extras.join(', ')}`)
  return parts.join(' ')
}

export async function mockChatReply(message, conversationId) {
  await delay(700) // feels like the AI is "thinking"

  const text = message.toLowerCase().trim()
  const reply = (response, properties = []) => ({ response, properties, conversationId })

  if (/^(hi|hello|hey|namaste)\b/.test(text)) {
    return reply(
      'Hello! Tell me what you are looking for, for example: "2 BHK in Pune under 70 lakhs".',
    )
  }

  if (/\bcompare\b/.test(text)) {
    return reply('Comparing properties will be added in Module 4. For now, try a property search.')
  }

  const previous = memory.get(conversationId)
  let filters = extractFilters(text)

  // Follow-up: "show cheaper properties than the previous results"
  if (/cheaper|less expensive|lower price|lower budget/.test(text)) {
    if (!previous || previous.properties.length === 0) {
      return reply('Please search for some properties first, then I can show cheaper ones.')
    }
    const lowest = Math.min(...previous.properties.map((p) => Number(p.price)))
    filters = { ...previous.filters, minPrice: undefined, maxPrice: lowest - 1 }
  } else if (!hasAnyFilter(filters)) {
    return reply(
      'I could not find any requirement in that. Try mentioning BHK, location, budget, parking or amenities.',
    )
  }

  const page = await searchProperties({
    city: filters.city,
    location: filters.location,
    minPrice: filters.minPrice,
    maxPrice: filters.maxPrice,
    bhk: filters.bhk,
    amenities: filters.amenities,
    page: 0,
    // Parking is filtered here in the browser, so fetch a few more first
    size: filters.parking ? 50 : MAX_SHOWN,
  })

  let results = page.content ?? []
  let total = page.totalElements ?? results.length

  if (filters.parking) {
    results = results.filter((property) => property.parking)
    total = results.length
  }

  const shown = results.slice(0, MAX_SHOWN)
  memory.set(conversationId, { filters, properties: shown })

  const summary = describeFilters(filters)

  if (shown.length === 0) {
    return reply(
      `I could not find any ${summary} in the database. Try a higher budget or fewer filters.`,
    )
  }

  const count = `${total} matching ${total === 1 ? 'property' : 'properties'}`
  const top = total > shown.length ? ` Here are the top ${shown.length}.` : ''
  return reply(`I found ${count} for ${summary}.${top} (Demo mode: this reply is a mock, the properties are real database records.)`, shown)
}