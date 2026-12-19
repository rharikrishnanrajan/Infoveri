const listeners = new Set()

export function subscribeApiEvents(listener) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

export function emitApiEvent(type, detail) {
  for (const listener of listeners) {
    listener({ type, detail })
  }
}
