import type { AckView, DispatcherNoticeView, IncidentDetail } from '../../types/incident'
import { ackLabel, formatTime, NOTICE_LABEL } from '../../utils/labels'
import { Panel } from '../ui'
import { AlertTag } from './AlertTag'

export function NoticesPanel({ detail }: { detail: IncidentDetail }) {
  const [newest, ...older] = detail.notices.toSorted((a, b) => b.id - a.id)
  if (!newest) return null
  return (
    <Panel title="Who has acknowledged">
      <p className="text-sm">
        <NoticeTitle notice={newest} />
      </p>
      <table className="mt-2 w-full text-left text-sm">
        <tbody>
          {newest.acks.map((ack) => (
            <tr key={`${ack.party} ${ack.offerId}`} className="border-t border-slate-800">
              <th scope="row" className="w-1/2 py-2 pr-3 font-medium">
                {ackLabel(ack, detail.offers)}
              </th>
              <td className="py-2">
                <AckState ack={ack} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {older.length > 0 && (
        <div className="mt-3 text-xs text-slate-400">
          <h3 className="font-semibold">Earlier</h3>
          <ul>
            {older.map((notice) => (
              <li key={notice.id}>
                <NoticeTitle notice={notice} />
              </li>
            ))}
          </ul>
        </div>
      )}
    </Panel>
  )
}

function NoticeTitle({ notice }: { notice: DispatcherNoticeView }) {
  return (
    <>
      <span className="tabular-nums">{formatTime(notice.createdAt)}</span>{' '}
      <strong>{NOTICE_LABEL[notice.messageKey] ?? notice.messageKey}</strong>
      {notice.meetingPoint && `, ${notice.meetingPoint.label}`}
    </>
  )
}

export function AckState({ ack }: { ack: AckView }) {
  if (ack.acknowledgedAt) return <>&quot;Got it&quot; at {formatTime(ack.acknowledgedAt)}</>
  if (ack.overdue) return <AlertTag>Overdue: not acknowledged</AlertTag>
  return <span className="text-slate-300">Waiting for &quot;Got it&quot;</span>
}
