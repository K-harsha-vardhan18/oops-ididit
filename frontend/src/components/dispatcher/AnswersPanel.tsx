import { useRef } from 'react'
import { useReportSeen } from '../../hooks/useReportSeen'
import { QUESTIONS, type AnswerView, type IncidentDetail } from '../../types/incident'
import { newestAnswer } from '../../utils/answers'
import { ANSWER_LABEL, formatTime, PARTY_LABEL, QUESTION_LABEL } from '../../utils/labels'
import { Panel } from '../ui'

interface AnswersPanelProps {
  detail: IncidentDetail
  updatedAt: number
  onSeen: (answerIds: number[]) => void
}

export function AnswersPanel({ detail, updatedAt, onSeen }: AnswersPanelProps) {
  const { answers, currentAnswers } = detail
  const container = useRef<HTMLDivElement>(null)
  useReportSeen(container, answers, updatedAt, onSeen)

  const newest = QUESTIONS.flatMap((question) => [
    newestAnswer(answers, question, 'REPORTER')?.id,
    newestAnswer(answers, question, 'VOLUNTEER')?.id,
  ])
  const replaced = answers.filter((a) => !newest.includes(a.id))

  return (
    <Panel title="Answers">
      <div ref={container}>
        <table className="w-full text-left text-sm">
          <thead className="text-slate-400">
            <tr>
              <th scope="col" className="pr-3 pb-2 font-medium">Question</th>
              <th scope="col" className="pr-3 pb-2 font-medium">Reporter</th>
              <th scope="col" className="pb-2 font-medium">Volunteer</th>
            </tr>
          </thead>
          <tbody>
            {QUESTIONS.map((question) => {
              const counts = currentAnswers.find((a) => a.question === question)
              return (
                <tr key={question} className="border-t border-slate-800 align-top">
                  <th scope="row" className="py-2 pr-3 font-medium">
                    {QUESTION_LABEL[question]}
                  </th>
                  <AnswerCell
                    answer={newestAnswer(answers, question, 'REPORTER')}
                    countsId={counts?.id}
                  />
                  <AnswerCell
                    answer={newestAnswer(answers, question, 'VOLUNTEER')}
                    countsId={counts?.id}
                  />
                </tr>
              )
            })}
          </tbody>
        </table>
        <p className="mt-3 text-xs text-slate-400">
          The volunteer&apos;s answer counts if there is one. Answers that do not count are struck
          through. &quot;Not sure&quot; is treated as the worse answer.
        </p>
        {replaced.length > 0 && (
          <div className="mt-3 text-xs text-slate-300">
            <h3 className="font-semibold">Changed answers</h3>
            <ul>
              {replaced.map((a) => (
                <li key={a.id}>
                  <span className="tabular-nums">{formatTime(a.answeredAt ?? a.receivedAt)}</span>{' '}
                  {PARTY_LABEL[a.source]}: {QUESTION_LABEL[a.question]} {ANSWER_LABEL[a.value]}
                </li>
              ))}
            </ul>
          </div>
        )}
      </div>
    </Panel>
  )
}

function AnswerCell({ answer, countsId }: { answer?: AnswerView; countsId?: number }) {
  if (!answer) return <td className="py-2 pr-3 text-slate-500">No answer</td>
  const counts = answer.id === countsId
  return (
    <td className="py-2 pr-3">
      <span className={counts ? 'font-semibold' : 'text-slate-400 line-through'}>
        {ANSWER_LABEL[answer.value]}
      </span>
      {counts && answer.worse && (
        <span className="ml-2 rounded border border-red-400 px-1 text-xs font-bold text-red-200">
          Worse
        </span>
      )}
      <span className="block text-xs text-slate-400 tabular-nums">
        {formatTime(answer.answeredAt ?? answer.receivedAt)}
      </span>
    </td>
  )
}
