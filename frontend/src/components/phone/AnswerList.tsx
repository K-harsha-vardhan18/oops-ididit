import type { PendingAnswers } from '../../hooks/useAnswerSender'
import { QUESTIONS, type AnswerSource, type AnswerView, type QuestionKey } from '../../types/incident'
import { ANSWER_TEXT, newestAnswer, questionText } from '../../utils/answers'
import type { Translate } from '../../utils/language'
import type { MessageKey } from '../../i18n'
import { ANSWER_ICONS } from './answerIcons'
import { CheckIcon, QuestionPicture, WarningIcon } from './icons'

interface AnswerListProps {
  t: Translate
  source: AnswerSource
  answers: AnswerView[]
  pending: PendingAnswers
  onChange: (question: QuestionKey) => void
  onRetry: (question: QuestionKey) => void
}

/** What was answered so far, and how far each answer has got. */
export function AnswerList({ t, source, answers, pending, onChange, onRetry }: AnswerListProps) {
  return (
    <ul className="divide-y-2 divide-slate-200 rounded-xl border-2 border-slate-300">
      {QUESTIONS.map((question) => {
        const waiting = pending[question]
        const saved = newestAnswer(answers, question, source)
        const value = waiting?.value ?? saved?.value
        const failed = waiting?.state === 'FAILED'
        const AnswerIcon = value && ANSWER_ICONS[value]
        const state: MessageKey | null = waiting
          ? failed
            ? 'status.notSent'
            : 'status.sending'
          : saved
            ? saved.seenByDispatcher
              ? 'status.dispatcherReceived'
              : 'status.sent'
            : null
        return (
          <li key={question} className="flex min-h-18 items-center gap-3 p-2">
            <QuestionPicture question={question} className="h-9 w-9" />
            <div className="grow">
              <p className="text-base leading-tight">{t(questionText(question, 'title'))}</p>
              <p className="flex min-h-7 flex-wrap items-center gap-x-2 text-lg font-bold">
                {AnswerIcon && <AnswerIcon className="h-5 w-5" />}
                {value && t(ANSWER_TEXT[value])}
                {state && (
                  <span
                    role="status"
                    className={`flex items-center gap-1 text-sm font-semibold ${
                      failed ? 'text-red-800' : 'text-slate-700'
                    }`}
                  >
                    {failed && <WarningIcon className="h-4 w-4" />}
                    {state === 'status.dispatcherReceived' && <CheckIcon className="h-4 w-4" />}
                    {t(state)}
                  </span>
                )}
              </p>
            </div>
            {value && (
              <button
                type="button"
                aria-label={`${t(failed ? 'action.tryAgain' : 'action.change')}: ${t(questionText(question, 'title'))}`}
                onClick={() => (failed ? onRetry(question) : onChange(question))}
                className="min-h-14 w-24 shrink-0 rounded-lg border-2 border-slate-700 px-2 text-sm leading-tight font-bold active:bg-slate-200"
              >
                {t(failed ? 'action.tryAgain' : 'action.change')}
              </button>
            )}
          </li>
        )
      })}
    </ul>
  )
}
