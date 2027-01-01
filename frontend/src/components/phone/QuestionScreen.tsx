import { useSpokenText } from '../../hooks/useSpokenText'
import { useTapGuard } from '../../hooks/useTapGuard'
import { QUESTIONS, type AnswerValue, type Language, type QuestionKey } from '../../types/incident'
import { ANSWER_TEXT, questionText } from '../../utils/answers'
import type { Translate } from '../../utils/language'
import { ANSWER_ICONS } from './answerIcons'
import { AudioButton } from './AudioButton'
import { QuestionPicture } from './icons'

const VALUES: AnswerValue[] = ['YES', 'NO', 'NOT_SURE']

interface QuestionScreenProps {
  t: Translate
  language: Language
  question: QuestionKey
  /** The answer known so far, shown as marked. */
  selected: AnswerValue | null
  /** Changes when something above the buttons may have moved them. */
  layoutKey: string | number
  onAnswer: (question: QuestionKey, value: AnswerValue) => void
}

/** One question with a picture and three large buttons. A tap sends the answer at once. */
export function QuestionScreen({
  t,
  language,
  question,
  selected,
  layoutKey,
  onAnswer,
}: QuestionScreenProps) {
  const spoken = useSpokenText(language, [
    questionText(question, 'title'),
    questionText(question, 'hint'),
  ])
  const tappedTooSoon = useTapGuard(`${question} ${layoutKey} ${spoken.available}`)
  const headingId = `question-${question}`

  return (
    <section aria-labelledby={headingId}>
      <p className="text-base font-semibold text-slate-700">
        {t('question.progress', { number: QUESTIONS.indexOf(question) + 1 })}
      </p>
      <div className="mt-1 flex min-h-24 items-center gap-4">
        <QuestionPicture question={question} className="h-20 w-20" />
        <div aria-live="polite" className="grow">
          <h1 id={headingId} className="text-2xl leading-tight font-bold">
            {t(questionText(question, 'title'))}
          </h1>
          <p className="mt-1 text-lg leading-snug">{t(questionText(question, 'hint'))}</p>
        </div>
        <AudioButton t={t} spoken={spoken} />
      </div>
      <div className="mt-2 grid gap-2">
        {VALUES.map((value) => {
          const AnswerIcon = ANSWER_ICONS[value]
          const marked = value === selected
          return (
            <button
              key={value}
              type="button"
              aria-pressed={marked}
              onClick={() => {
                if (!tappedTooSoon()) onAnswer(question, value)
              }}
              className={`flex min-h-16 items-center gap-4 rounded-xl border-4 px-5 text-2xl font-bold active:bg-blue-800 active:text-white ${
                marked ? 'border-blue-800 bg-blue-100' : 'border-slate-800 bg-white'
              }`}
            >
              <AnswerIcon className="h-9 w-9" />
              {t(ANSWER_TEXT[value])}
              {/* Marked by shape too, not only by colour. */}
              <span
                aria-hidden="true"
                className={`ml-auto h-7 w-7 rounded-full border-4 border-current ${
                  marked ? 'bg-current ring-4 ring-white ring-inset' : ''
                }`}
              />
            </button>
          )
        })}
      </div>
    </section>
  )
}
