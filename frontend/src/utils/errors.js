export class RequestError extends Error {
  constructor(message, details = {}) {
    super(message)
    this.name = 'RequestError'
    Object.assign(this, details)
  }
}
