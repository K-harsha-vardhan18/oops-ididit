import type { IncidentDetail, OfferView } from '../../types/incident'
import {
  formatTime,
  OFFER_LABEL,
  PARTY_LABEL,
  SEARCH_LABEL,
  TIER_LABEL,
} from '../../utils/labels'
import { MockLabel } from '../MockLabel'
import { Panel } from '../ui'
import { LinkRow } from './LinkRow'

const languageName = (language: string) => (language === 'HI' ? 'Hindi' : 'English')

export function PeoplePanel({ detail }: { detail: IncidentDetail }) {
  const { nearest, driver, offers, summary } = detail
  const active = offers.filter((o) => o.id === nearest?.id || o.id === driver?.id)
  const closedOffers = offers.filter((o) => !active.includes(o))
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
        <Person title={PARTY_LABEL.VOLUNTEER}>
          {active.map((offer) => (
            <Volunteer key={offer.id} offer={offer} />
          ))}
          {active.length === 0 && <p>{SEARCH_LABEL[summary.volunteer]}</p>}
          {summary.noDriverFound && <p>No driver found</p>}
          {closedOffers.length > 0 && (
            <ul className="mt-1 text-xs text-slate-400">
              {closedOffers.map((offer) => (
                <li key={offer.id}>
                  {formatTime(offer.offeredAt)} {offer.volunteerName}: {OFFER_LABEL[offer.status]}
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

function Volunteer({ offer }: { offer: OfferView }) {
  return (
    <>
      <p>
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
      <LinkRow path={offer.linkPath} label="volunteer" />
    </>
  )
}
