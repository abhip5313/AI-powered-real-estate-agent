import { useEffect, useRef, useState } from 'react'
import { sendChatMessage, USE_MOCK_CHAT } from '../../api/chatApi'
import { getErrorMessage } from '../../utils/errors'
import ChatInput from './ChatInput'
import MessageBubble from './MessageBubble'
import TypingIndicator from './TypingIndicator'
import ErrorMessage from '../ErrorMessage'

const STORAGE_KEY = 'punehomes-chat-v1'
const MAX_STORED_MESSAGES = 40

const WELCOME_MESSAGE = {
  id: 0,
  role: 'assistant',
  text: 'Hi! I am your property assistant. Describe what you are looking for and I will search the database for you. After a search you can also ask me to compare properties, for example "Compare #1 and #3".',
  properties: [],
  comparison: [],
}

const SUGGESTIONS = [
  'Find a 2 BHK in Pune under 70 lakhs',
  'Show properties in Hinjewadi with parking',
  'Show 3 BHK properties with a gym and swimming pool',
  'Show cheaper properties than the previous results',
]

function newConversationId() {
  return crypto.randomUUID?.() ?? `session-${Date.now()}`
}

function createSession() {
  return { conversationId: newConversationId(), messages: [WELCOME_MESSAGE] }
}

// Loads the saved chat from the browser. Falls back to a fresh chat if nothing valid is saved.
function loadSession() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const saved = JSON.parse(raw)
      if (
        typeof saved.conversationId === 'string' &&
        Array.isArray(saved.messages) &&
        saved.messages.length > 0
      ) {
        return saved
      }
    }
  } catch {
    // Blocked storage or broken JSON: just start a fresh chat
  }
  return createSession()
}

export default function ChatInterface() {
  const [session] = useState(loadSession)

  const [messages, setMessages] = useState(session.messages)
  const [conversationId, setConversationId] = useState(session.conversationId)
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)

  const bottomRef = useRef(null)
  const nextId = useRef(Math.max(0, ...session.messages.map((message) => message.id)) + 1)
  const lastText = useRef('')

  // Save the chat every time it changes
  useEffect(() => {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          conversationId,
          messages: messages.slice(-MAX_STORED_MESSAGES),
        }),
      )
    } catch {
      // Storage full or blocked: the chat still works, it just will not be remembered
    }
  }, [messages, conversationId])

  // Always scroll to the newest message
  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, loading, error])

  const send = async (text, { retry = false } = {}) => {
    const trimmed = text.trim()
    if (!trimmed || loading) return

    lastText.current = trimmed
    setError(null)
    setLoading(true)

    if (!retry) {
      const userMessage = { id: nextId.current++, role: 'user', text: trimmed }
      setMessages((current) => [...current, userMessage])
      setInput('')
    }

    try {
      const data = await sendChatMessage({ message: trimmed, conversationId })
      const assistantMessage = {
        id: nextId.current++,
        role: 'assistant',
        text: data.response,
        properties: data.properties ?? [],
        comparison: data.comparison ?? [],
      }
      setMessages((current) => [...current, assistantMessage])
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  const startNewChat = () => {
    setMessages([WELCOME_MESSAGE])
    setInput('')
    setError(null)
    setConversationId(newConversationId())
  }

  const showSuggestions = messages.length === 1 && !loading

  // "#1, #2..." always mean the newest search, so the Compare button belongs to the newest cards only
  const newestCardsId = [...messages].reverse().find((message) => message.properties?.length > 0)?.id

  return (
    <div className="flex h-[calc(100vh-13rem)] min-h-[520px] flex-col overflow-hidden rounded-2xl bg-slate-50 shadow-sm ring-1 ring-slate-200">
      {/* Header */}
      <div className="flex items-center justify-between border-b border-slate-200 bg-white px-4 py-3">
        <div>
          <h1 className="font-semibold text-slate-900">🤖 AI Property Assistant</h1>
          {USE_MOCK_CHAT && (
            <span className="mt-0.5 inline-block rounded-full bg-amber-100 px-2 py-0.5 text-xs font-medium text-amber-800">
              Demo mode (mock AI)
            </span>
          )}
        </div>
        <button
          type="button"
          onClick={startNewChat}
          className="rounded-lg px-3 py-1.5 text-sm font-medium text-slate-600 ring-1 ring-slate-300 hover:bg-slate-100"
        >
          New chat
        </button>
      </div>

      {/* Messages */}
      <div className="flex-1 space-y-4 overflow-y-auto p-4">
        {messages.map((message) => (
          <MessageBubble
            key={message.id}
            message={message}
            onAsk={send}
            canCompare={message.id === newestCardsId}
            disabled={loading}
          />
        ))}

        {showSuggestions && (
          <div className="flex flex-wrap gap-2 pt-2">
            {SUGGESTIONS.map((suggestion) => (
              <button
                key={suggestion}
                type="button"
                onClick={() => send(suggestion)}
                className="rounded-full bg-white px-3 py-1.5 text-sm text-indigo-700 ring-1 ring-indigo-200 transition hover:bg-indigo-50"
              >
                {suggestion}
              </button>
            ))}
          </div>
        )}

        {loading && <TypingIndicator />}

        {error && (
          <ErrorMessage message={error} onRetry={() => send(lastText.current, { retry: true })} />
        )}

        <div ref={bottomRef} />
      </div>

      {/* Input */}
      <ChatInput
        value={input}
        onChange={setInput}
        onSend={() => send(input)}
        disabled={loading}
      />
    </div>
  )
}