import type { ReactNode } from 'react'
import type { AnswerValue } from '../../types/incident'
import { CheckIcon, CrossIcon, QuestionIcon, type IconProps } from './icons'

export const ANSWER_ICONS: Record<AnswerValue, (props: IconProps) => ReactNode> = {
  YES: CheckIcon,
  NO: CrossIcon,
  NOT_SURE: QuestionIcon,
}
