import { Link } from 'react-router-dom'
import { dispatcherApi } from '../../api/dispatcher'
import { AlertTag } from '../../components/dispatcher/AlertTag'
import { ConnectionNote } from '../../components/dispatcher/ConnectionNote'
import { ConsoleTabs } from '../../components/dispatcher/ConsoleTabs'
import { CreateIncidentForm } from '../../components/dispatcher/CreateIncidentForm'
import { PinGate } from '../../components/dispatcher/PinGate'
import { Layout } from '../../components/Layout'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import { Panel } from '../../components/ui'
import { usePolledQuery } from '../../hooks/usePolledQuery'
import type { IncidentSummary } from '../../types/incident'
import { formatPlace, formatTime, INCIDENT_LABEL, SEARCH_LABEL } from '../../utils/labels'

export function IncidentListPage() {
  return (
    <Layout wide title="Dispatcher console" mock="not a real control room">
      <PinGate>
        <ConsoleTabs />
        <div className="grid items-start gap-6 xl:grid-cols-[1fr_420px]">
          <IncidentTable />
          <CreateIncidentForm />
        </div>
      </PinGate>
    </Layout>
  )
}

function IncidentTable() {
  const { data, error, isError, dataUpdatedAt } = usePolledQuery(
    ['incidents'],
    dispatcherApi.list,
  )
  return (
    <Panel title="Incidents, newest first">
      {isError && <ConnectionNote error={error} updatedAt={dataUpdatedAt} />}
      {!data && !isError && <LoadingSpinner />}
      {data?.length === 0 && (
        <p className="text-sm text-slate-300">No incidents yet. Create one to start.</p>
      )}
      {data && data.length > 0 && (
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="text-slate-400">
              <tr>
                {['No.', 'Raised', 'From', 'Place', 'Status', 'Volunteer', 'Instruction', 'Alerts'].map(
                  (heading) => (
                    <th key={heading} scope="col" className="py-2 pr-4 font-medium">
                      {heading}
                    </th>
                  ),
                )}
              </tr>
            </thead>
            <tbody>
              {data.map((incident) => (
                <IncidentRow key={incident.id} incident={incident} />
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Panel>
  )
}

function IncidentRow({ incident }: { incident: IncidentSummary }) {
  const closed = incident.status === 'COMPLETED' || incident.status === 'CANCELLED'
  return (
    <tr className="border-t border-slate-800 align-top">
      <td className="py-2.5 pr-4">
        <Link
          to={`/dispatcher/incidents/${incident.id}`}
          className="font-semibold text-sky-300 underline underline-offset-2"
        >
          {incident.id}
        </Link>
      </td>
      <td className="py-2.5 pr-4 tabular-nums">{formatTime(incident.createdAt)}</td>
      <td className="py-2.5 pr-4">{incident.source === 'WEB' ? 'Web page' : 'Phone call'}</td>
      <td className="py-2.5 pr-4 tabular-nums">
        {incident.location ? formatPlace(incident.location) : 'Not known'}
      </td>
      <td className="py-2.5 pr-4">{INCIDENT_LABEL[incident.status]}</td>
      <td className="py-2.5 pr-4">
        {closed ? '–' : SEARCH_LABEL[incident.volunteer]}
        {incident.noDriverFound && ', no driver found'}
      </td>
      <td className="py-2.5 pr-4">{incident.instruction === 'MEET' ? 'Meet' : 'Stay'}</td>
      <td className="space-x-1 py-2">
        {incident.meetProblemAlert && <AlertTag>Meet: check now</AlertTag>}
        {incident.reporterWorseAlert && <AlertTag>Reporter: worse</AlertTag>}
        {incident.breathingAlert && <AlertTag>Breathing</AlertTag>}
        {incident.victimWorseAlert && <AlertTag>Victim is worse</AlertTag>}
        {incident.noVolunteerAlert && <AlertTag>No volunteer</AlertTag>}
        {incident.unacknowledgedAlert && <AlertTag>Not acknowledged</AlertTag>}
      </td>
    </tr>
  )
}
