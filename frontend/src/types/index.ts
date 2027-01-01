import type { Language, Tier } from './incident'

export type Speciality =
  | 'MEDICAL'
  | 'SECURITY'
  | 'TECHNICAL'
  | 'GENERAL_SUPPORT'

export type Urgency = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'

export type RequestStatus =
  | 'CREATED'
  | 'ASSIGNED'
  | 'COMPLETED'
  | 'UNASSIGNED'
  | 'CANCELLED'

export type AssignmentStatus =
  | 'ASSIGNED'
  | 'ACCEPTED'
  | 'COMPLETED'
  | 'REJECTED'
  | 'EXPIRED'
  | 'CANCELLED'

export type VolunteerStatus = 'AVAILABLE' | 'BUSY' | 'INACTIVE'

export interface Hub {
  id: number
  name: string
  latitude: number
  longitude: number
}

export interface HubRequest {
  name: string
  latitude: number
  longitude: number
}

export interface Volunteer {
  id: number
  name: string
  phoneNumber: string
  status: VolunteerStatus
  specialities: Speciality[]
  hubId: number
  hubName: string
  latitude: number | null
  longitude: number | null
  tier: Tier
  language: Language
  verified: boolean
  phoneChecked: boolean
  certificateChecked: boolean
  licenceChecked: boolean
  vehicleChecked: boolean
}

/** Optional fields added for the hackathon. If missing, the server uses defaults. */
export interface VolunteerExtras {
  latitude?: number | null
  longitude?: number | null
  tier?: Tier
  language?: Language
  verified?: boolean
  phoneChecked?: boolean
  certificateChecked?: boolean
  licenceChecked?: boolean
  vehicleChecked?: boolean
}

export interface VolunteerRequest extends VolunteerExtras {
  name: string
  phoneNumber: string
  hubId: number
  specialities: Speciality[]
}

export interface VolunteerUpdateRequest extends VolunteerExtras {
  name: string
  phoneNumber: string
  status: VolunteerStatus
  hubId: number
  specialities: Speciality[]
}

export interface HelpRequest {
  id: number
  requestType: Speciality
  urgency: Urgency
  latitude: number
  longitude: number
  hubId: number
  hubName: string
  status: RequestStatus
  createdAt: string
}

export interface HelpRequestCreate {
  requestType: Speciality
  urgency: Urgency
  latitude: number
  longitude: number
}

export interface Assignment {
  id: number
  requestId: number
  volunteerId: number
  volunteerName: string
  status: AssignmentStatus
  assignedAt: string
}

export interface AssignmentAcceptResponse {
  id: number
  requestId: number
  volunteerId: number
  status: AssignmentStatus
  assignedAt: string
  latitude: number
  longitude: number
  requestType: Speciality
  urgency: Urgency
}

export interface ApiError {
  timestamp: string
  status: number
  error: string
  message: string
  path: string
  /** Short reason listed in docs/INTERFACES.md, or null. */
  code?: string | null
  violations?: { field: string; message: string }[]
}

export const SPECIALITIES: Speciality[] = [
  'MEDICAL',
  'SECURITY',
  'TECHNICAL',
  'GENERAL_SUPPORT',
]

export const URGENCIES: Urgency[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL']

export const VOLUNTEER_STATUSES: VolunteerStatus[] = [
  'AVAILABLE',
  'BUSY',
  'INACTIVE',
]
