import { useParams } from 'react-router-dom'
import { ambulanceApi } from '../../api/links'
import { BaseMap } from '../../components/map/BaseMap'
import { NoticePanel } from '../../components/phone/NoticePanel'
import { ActionError, PageStatus } from '../../components/phone/PageStatus'
import { PhonePage } from '../../components/phone/PhonePage'
import { useLinkView } from '../../hooks/useLinkView'
import type { AmbulanceView } from '../../types/incident'
import { errorText } from '../../utils/errorText'
import { translator, useDeviceLanguage, type Translate } from '../../utils/language'

export function AmbulancePage() {
  const { token = '' } = useParams()
  const { view, action, ...link } = useLinkView('ambulance', token, ambulanceApi.get)
  const [language, setLanguage] = useDeviceLanguage('ambulance')
  const t = translator(language)

  return (
    <PhonePage t={t} language={language} onLanguage={setLanguage} callButton={false}>
      <h1 className="text-2xl font-bold">{t('ambulance.title')}</h1>
      <p className="rounded-lg border-2 border-dashed border-slate-700 px-3 py-2 text-base font-semibold">
        {t('ambulance.mock')}
      </p>
      {!view ? (
        <PageStatus
          t={t}
          notFound={link.notFound}
          unreachable={link.unreachable}
          withVictim={false}
        />
      ) : (
        <>
          {/* A completed incident has no instruction any more. */}
          {view.status !== 'COMPLETED' && (
            <NoticePanel
              t={t}
              party="AMBULANCE"
              notice={view.notice}
              unreachable={link.unreachable}
              acknowledging={action.isPending}
              onAcknowledge={(id) => action.mutate(() => ambulanceApi.acknowledge(token, id))}
            />
          )}
          {action.isError && <ActionError>{t(errorText(action.error))}</ActionError>}
          {view.status === 'COMPLETED' ? (
            <p role="status" className="text-xl font-bold">
              {t('incident.closed')}
            </p>
          ) : (
            view.status !== 'CANCELLED' && <Destination t={t} view={view} />
          )}
        </>
      )}
    </PhonePage>
  )
}

function Destination({ t, view }: { t: Translate; view: AmbulanceView }) {
  const meetingPoint = view.notice?.instruction === 'MEET' ? view.notice.meetingPoint : null
  const places = []
  if (view.base) {
    places.push({ location: view.base.location, label: view.base.name })
  }
  if (view.incidentLocation) {
    places.push({ location: view.incidentLocation, label: t('ambulance.accident') })
  }
  if (meetingPoint) {
    places.push({ location: meetingPoint.location, label: t('ambulance.meetingPoint') })
  }
  if (!view.incidentLocation && !meetingPoint) {
    return <p className="text-xl font-bold">{t('ambulance.waitingForLocation')}</p>
  }
  return (
    <section>
      <h2 className="min-h-14 text-xl font-bold">
        {t(meetingPoint ? 'ambulance.meetingPoint' : 'ambulance.accident')}
        {meetingPoint && (
          <span className="block text-base font-semibold">{meetingPoint.label}</span>
        )}
      </h2>
      <BaseMap
        label={t(meetingPoint ? 'ambulance.meetingPoint' : 'ambulance.accident')}
        places={places}
        routes={[{ points: view.route, color: '#1e40af' }]}
        className="h-[55dvh] min-h-72 rounded-xl border-2 border-slate-700"
      />
    </section>
  )
}
