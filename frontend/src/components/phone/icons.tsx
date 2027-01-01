// Simple drawings for the phone pages. They repeat what the text next to them says,
// so screen readers skip them.
import type { ReactNode } from 'react'
import type { QuestionKey } from '../../types/incident'

export interface IconProps {
  className?: string
}

function Icon({ className = 'h-6 w-6', children }: IconProps & { children: ReactNode }) {
  return (
    <svg
      viewBox="0 0 24 24"
      className={`shrink-0 ${className}`}
      fill="none"
      stroke="currentColor"
      strokeWidth={2.2}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {children}
    </svg>
  )
}

export const PhoneIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M6 3h3l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z" />
  </Icon>
)

export const StopIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M8 2.5h8L21.5 8v8L16 21.5H8L2.5 16V8z" />
    <path d="M7.5 12h9" strokeWidth={3} />
  </Icon>
)

export const GoIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M4 12h15M13 5.5 19.5 12 13 18.5" strokeWidth={3} />
  </Icon>
)

export const CheckIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="m4.5 12.5 5 5 10-11" strokeWidth={3} />
  </Icon>
)

export const CrossIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="m6 6 12 12M18 6 6 18" strokeWidth={3} />
  </Icon>
)

export const QuestionIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M8 8.5a4 4 0 1 1 6 3.5c-1.5.9-2 1.5-2 3" strokeWidth={3} />
    <path d="M12 19.5v.01" strokeWidth={3.5} />
  </Icon>
)

export const WarningIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M12 3 22 20.5H2z" />
    <path d="M12 10v4.5M12 17.5v.01" />
  </Icon>
)

export const PinIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M12 21.5s7-6.5 7-12a7 7 0 0 0-14 0c0 5.5 7 12 7 12z" />
    <circle cx="12" cy="9.5" r="2.5" />
  </Icon>
)

export const SpeakerIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M4 9.5v5h3.5l5 4v-13l-5 4z" />
    <path d="M16 9.5a4 4 0 0 1 0 5M18.5 7a7.5 7.5 0 0 1 0 10" />
  </Icon>
)

export const SilentIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M4 9.5v5h3.5l5 4v-13l-5 4z" />
    <path d="m16 9.5 5 5M21 9.5l-5 5" />
  </Icon>
)

export const MessageIcon = (props: IconProps) => (
  <Icon {...props}>
    <path d="M4 4.5h16v11.5h-9L6.5 20v-4H4z" />
    <path d="M8 10.2v.01M12 10.2v.01M16 10.2v.01" strokeWidth={3} />
  </Icon>
)

/** One picture for each of the four questions. */
export function QuestionPicture({ question, className }: IconProps & { question: QuestionKey }) {
  switch (question) {
    case 'REACTS': // A face with sound waves: calling to someone
      return (
        <Icon className={className}>
          <circle cx="8" cy="12" r="5.5" />
          <path d="M6 11v.01M10 11v.01M6.5 14.5h3M16.5 9a5 5 0 0 1 0 6M19.5 6.5a9 9 0 0 1 0 11" />
        </Icon>
      )
    case 'BREATHING': // Lungs
      return (
        <Icon className={className}>
          <path d="M12 3v9M12 9.5 8.5 12M12 9.5l3.5 2.5" />
          <path d="M8.5 7C5 8.5 3 13 3 17.5 3 21 8.5 20.5 8.5 17zM15.5 7C19 8.5 21 13 21 17.5c0 3.5-5.5 3-5.5-.5z" />
        </Icon>
      )
    case 'BLEEDING': // A drop
      return (
        <Icon className={className}>
          <path d="M12 2.5s-7 7.5-7 12a7 7 0 0 0 14 0c0-4.5-7-12-7-12z" />
          <path d="M8.5 15a3.5 3.5 0 0 0 3 3.3" />
        </Icon>
      )
    case 'TRAPPED': // A car above a person lying down
      return (
        <Icon className={className}>
          <path d="M3 12V8.5l2.5-.5L8 4h7l3 4 3 .7V12z" />
          <circle cx="7" cy="12" r="1.7" fill="currentColor" />
          <circle cx="17" cy="12" r="1.7" fill="currentColor" />
          <circle cx="4.5" cy="19" r="1.7" />
          <path d="M8 19.5h13" strokeWidth={3} />
        </Icon>
      )
  }
}
