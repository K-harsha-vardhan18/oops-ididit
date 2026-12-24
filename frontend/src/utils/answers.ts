import type {
  AnswerSource,
  AnswerValue,
  AnswerView,
  QuestionKey,
} from '../types/incident'
import type { MessageKey } from '../i18n'

/** The newest answer to a question from one source. */
export function newestAnswer(
  answers: AnswerView[],
  question: QuestionKey,
  source: AnswerSource,
): AnswerView | undefined {
  return answers
    .filter((a) => a.question === question && a.source === source)
    .reduce<AnswerView | undefined>((a, b) => (a && a.id > b.id ? a : b), undefined)
}

export function questionText(question: QuestionKey, part: 'title' | 'hint'): MessageKey {
  return `question.${question.toLowerCase() as Lowercase<QuestionKey>}.${part}`
}

export const ANSWER_TEXT: Record<AnswerValue, MessageKey> = {
  YES: 'answer.yes',
  NO: 'answer.no',
  NOT_SURE: 'answer.notSure',
}
