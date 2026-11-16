const EVENT_BUS_KEY = '__PETS_ME_COMPOSE_PANEL_EVENT_BUS__'
export const COMPOSE_PANEL_OPEN = 'compose-panel:open'
export const COMPOSE_PANEL_STATE = 'compose-panel:state'
export const COMPOSE_PANEL_SUBMIT = 'compose-panel:submit'
export const COMPOSE_PANEL_FORCE_CLOSE = 'compose-panel:force-close'
export const COMPOSE_PANEL_CLOSE_REQUEST = 'compose-panel:close-request'

function getEventStore() {
  const app = typeof getApp === 'function' ? getApp() : null
  if (!app) return {}
  if (!app.globalData) app.globalData = {}
  if (!app.globalData[EVENT_BUS_KEY]) app.globalData[EVENT_BUS_KEY] = {}

  return app.globalData[EVENT_BUS_KEY]
}

/**
 * 页面侧 ES Module 适配层，与原生 custom-tab-bar 共用同一全局事件存储。
 */
export function onComposePanelEvent(eventName, handler) {
  if (!eventName || typeof handler !== 'function') return

  const eventStore = getEventStore()
  const handlers = eventStore[eventName] || []
  if (!handlers.includes(handler)) handlers.push(handler)
  eventStore[eventName] = handlers
}

export function offComposePanelEvent(eventName, handler) {
  const eventStore = getEventStore()
  const handlers = eventStore[eventName]
  if (!handlers) return

  if (typeof handler !== 'function') {
    delete eventStore[eventName]
    return
  }

  const handlerIndex = handlers.indexOf(handler)
  if (handlerIndex >= 0) handlers.splice(handlerIndex, 1)
  if (handlers.length === 0) delete eventStore[eventName]
}

export function emitComposePanelEvent(eventName, payload) {
  const handlers = getEventStore()[eventName]
  if (!handlers?.length) return 0

  handlers.slice().forEach(handler => handler(payload))
  return handlers.length
}
