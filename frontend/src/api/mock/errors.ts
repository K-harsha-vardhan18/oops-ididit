/** Becomes an HTTP error answer in the adapter. */
export class MockError extends Error {
  readonly status: number
  readonly code: string | null

  constructor(status: number, code: string | null, message: string) {
    super(message)
    this.status = status
    this.code = code
  }
}

export const linkNotFound = () => new MockError(404, 'LINK_NOT_FOUND', 'Unknown link')
export const incidentClosed = () => new MockError(409, 'INCIDENT_CLOSED', 'The incident is closed')
export const offerClosed = () => new MockError(409, 'OFFER_CLOSED', 'The offer is closed')
