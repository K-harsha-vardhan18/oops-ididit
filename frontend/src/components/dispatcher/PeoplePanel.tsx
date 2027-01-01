import type { IncidentDetail, OfferView } from '../../types/incident'
import {
  formatTime,
  NOTICE_LABEL,
  OFFER_LABEL,
  PARTY_LABEL,
  SEARCH_LABEL,
  searchLabel,
  TIER_LABEL,
} from '../../utils/labels'
import { MockLabel } from '../MockLabel'
import { Panel } from '../ui'
import { LinkRow } from './LinkRow'
import { AckState } from './NoticesPanel'

const languageName = (language: string) => (language === 'HI' ? 'Hindi' : 'English')

export function PeoplePanel({ detail }: { detail: IncidentDetail }) {
  const { nearest, driver, offers } = detail
  const closedOffers = offers.filter((o) => o.id !== nearest?.id && o.id !== driver?.id)
  return (
    <Panel title="People" aside={<MockLabel>made-up names and numbers</MockLabel>}>
      <div className="space-y-4 text-sm">
        <Person title={PARTY_LABEL.REPORTER}>
          <p>
            {detail.reporterPhone ? <Phone number={detail.reporterPhone} /> : 'No phone number'},
            speaks {languageName(detail.reporterLanguage)}
          </p>
          <LinkRow path={detail.reporterLinkPath} label="reporter" />
        </Person>
        <Person title="Volunteers">
          <Volunteers detail={detail} />
          {closedOffers.length > 0 && (
            <ul className="mt-1 text-xs text-slate-400">
              {closedOffers.map((offer) => (
                <li key={offer.id}>
                  {formatTime(offer.offeredAt)} {offer.volunteerName} (
                  {searchLabel(offer).toLowerCase()}): {OFFER_LABEL[offer.status]}
                </li>
              ))}
            </ul>
          )}
        </Person>
        <Person title={PARTY_LABEL.AMBULANCE}>
          <p>{detail.ambulanceBase?.name ?? 'Chosen when the place is known'}</p>
          <LinkRow path={detail.ambulanceLinkPath} label="ambulance" />
        </Person>
      </div>
    </Panel>
  )
}

function Person({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section>
      <h3 className="font-semibold text-slate-400">{title}</h3>
      {children}
    </section>
  )
}

function Phone({ number }: { number: string }) {
  return (
    <a href={`tel:${number}`} className="font-semibold text-sky-300 underline">
      Call {number}
    </a>
  )
}

/** One entry for each search, or a shared one if the same person fills both. */
function Volunteers({ detail }: { detail: IncidentDetail }) {
  const { nearest, driver, meetDriver, summary } = detail
  const closed = summary.status === 'COMPLETED' || summary.status === 'CANCELLED'
  if (closed || summary.volunteer === 'WAITING_FOR_LOCATION') {
    // "I can help" works before the place is known.
    return nearest ? (
      <Volunteer offer={nearest} detail={detail} />
    ) : (
      <p>{SEARCH_LABEL[summary.volunteer]}</p>
    )
  }
  const nobody = 'Nobody is being asked now'
  let noDriver = nobody
  if (summary.noDriverFound) noDriver = 'No driver found'
  if (meetDriver) noDriver = `${meetDriver.volunteerName} can drive, but arrives after the ambulance`
  return (
    <div className="space-y-3">
      {nearest ? <Volunteer offer={nearest} detail={detail} /> : <Empty title="Nearest">{nobody}</Empty>}
      {driver && driver.id !== nearest?.id && <Volunteer offer={driver} detail={detail} />}
      {!driver && <Empty title="Driver">{noDriver}</Empty>}
    </div>
  )
}

function Empty({ title, children }: { title: string; children: string }) {
  return (
    <p>
      <strong className="text-amber-200">{title}:</strong> {children}
    </p>
  )
}

function Volunteer({ offer, detail }: { offer: OfferView; detail: IncidentDetail }) {
  const newest = detail.notices.toSorted((a, b) => b.id - a.id)[0]
  const ack = newest?.acks.find((a) => a.offerId === offer.id)
  return (
    <div>
      <p>
        <strong className="text-amber-200">{searchLabel(offer)}:</strong>{' '}
        <strong>{offer.volunteerName}</strong>, {TIER_LABEL[offer.tier]}, speaks{' '}
        {languageName(offer.language)}. <Phone number={offer.phoneNumber} />
      </p>
      <p className="text-slate-300">
        {OFFER_LABEL[offer.status]}
        {offer.status === 'ASSIGNED' &&
          offer.expiresAt &&
          `, until ${formatTime(offer.expiresAt)}`}
        {offer.acceptedAt && ` at ${formatTime(offer.acceptedAt)}`}
        {offer.arrivedAt && `, arrived at ${formatTime(offer.arrivedAt)}`}
        {offer.selfRequested && ', asked to help'}
      </p>
      {ack && (
        <p>
          {NOTICE_LABEL[newest.messageKey] ?? newest.messageKey}: <AckState ack={ack} />
        </p>
      )}
      <LinkRow path={offer.linkPath} label={searchLabel(offer).toLowerCase()} />
    </div>
  )
}
