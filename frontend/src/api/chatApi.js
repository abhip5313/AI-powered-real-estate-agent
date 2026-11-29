import client from './client'
import { mockChatReply } from '../utils/mockChat'

// Mock is ON unless you explicitly set VITE_USE_MOCK_CHAT=false in .env
export const USE_MOCK_CHAT = import.meta.env.VITE_USE_MOCK_CHAT !== 'false'

// Response shape (same for mock and real backend):
// { response: "text", properties: [ ...property records ], conversationId: "..." }
export async function sendChatMessage({ message, conversationId }) {
  if (USE_MOCK_CHAT) {
    return mockChatReply(message, conversationId)
  }

  // POST /api/chat  (built in Module 3)
  const { data } = await client.post('/api/chat', { message, conversationId })
  return data
}