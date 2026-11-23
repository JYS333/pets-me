var EVENT_BUS_KEY = '__PETS_ME_COMPOSE_PANEL_EVENT_BUS__'
var COMPOSE_PANEL_OPEN = 'compose-panel:open'
var COMPOSE_PANEL_STATE = 'compose-panel:state'
var COMPOSE_PANEL_SUBMIT = 'compose-panel:submit'
var COMPOSE_PANEL_FORCE_CLOSE = 'compose-panel:force-close'
var COMPOSE_PANEL_CLOSE_REQUEST = 'compose-panel:close-request'
var THEME_CHANGED = 'theme:changed'
var localEventStore = {}

/**
 * 自定义 TabBar 与页面组件运行在不同组件实例中，统一通过 App 全局存储通信。
 * @returns {Object} 事件处理器集合
 */
function getEventStore() {
  if (typeof getApp !== 'function') return localEventStore

  var app = getApp()
  if (!app) return localEventStore
  if (!app.globalData) app.globalData = {}
  if (!app.globalData[EVENT_BUS_KEY]) app.globalData[EVENT_BUS_KEY] = {}

  return app.globalData[EVENT_BUS_KEY]
}

function onComposePanelEvent(eventName, handler) {
  if (!eventName || typeof handler !== 'function') return

  var eventStore = getEventStore()
  var handlers = eventStore[eventName] || []

  if (handlers.indexOf(handler) < 0) handlers.push(handler)
  eventStore[eventName] = handlers
}

function offComposePanelEvent(eventName, handler) {
  var eventStore = getEventStore()
  var handlers = eventStore[eventName]

  if (!handlers) return
  if (typeof handler !== 'function') {
    delete eventStore[eventName]
    return
  }

  var handlerIndex = handlers.indexOf(handler)
  if (handlerIndex >= 0) handlers.splice(handlerIndex, 1)
  if (handlers.length === 0) delete eventStore[eventName]
}

function emitComposePanelEvent(eventName, payload) {
  var eventStore = getEventStore()
  var handlers = eventStore[eventName]

  if (!handlers || handlers.length === 0) return 0
  handlers.slice().forEach(function (handler) {
    handler(payload)
  })
  return handlers.length
}

module.exports = {
  COMPOSE_PANEL_OPEN: COMPOSE_PANEL_OPEN,
  COMPOSE_PANEL_STATE: COMPOSE_PANEL_STATE,
  COMPOSE_PANEL_SUBMIT: COMPOSE_PANEL_SUBMIT,
  COMPOSE_PANEL_FORCE_CLOSE: COMPOSE_PANEL_FORCE_CLOSE,
  COMPOSE_PANEL_CLOSE_REQUEST: COMPOSE_PANEL_CLOSE_REQUEST,
  THEME_CHANGED: THEME_CHANGED,
  onComposePanelEvent: onComposePanelEvent,
  offComposePanelEvent: offComposePanelEvent,
  emitComposePanelEvent: emitComposePanelEvent,
}
