import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { HomePage } from './pages/HomePage'
import { AccidentPage } from './pages/reporter/AccidentPage'
import { ReporterPage } from './pages/reporter/ReporterPage'
import { VolunteerLinkPage } from './pages/volunteer/VolunteerLinkPage'
import { AmbulancePage } from './pages/ambulance/AmbulancePage'
import { IncidentListPage } from './pages/dispatcher/IncidentListPage'
import { IncidentPage } from './pages/dispatcher/IncidentPage'
import { SmsOutboxPage } from './pages/dispatcher/SmsOutboxPage'
import { AdminLayout } from './pages/admin/AdminLayout'
import { HubsPage } from './pages/admin/HubsPage'
import { VolunteersPage } from './pages/admin/VolunteersPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<HomePage />} />

        <Route path="/accident" element={<AccidentPage />} />
        <Route path="/r/:token" element={<ReporterPage />} />
        <Route path="/v/:token" element={<VolunteerLinkPage />} />
        <Route path="/a/:token" element={<AmbulancePage />} />

        <Route path="/dispatcher" element={<IncidentListPage />} />
        <Route path="/dispatcher/incidents/:id" element={<IncidentPage />} />
        <Route path="/dispatcher/sms" element={<SmsOutboxPage />} />

        {/* The old report page. Other old addresses go to the home page. */}
        <Route path="/user/request" element={<Navigate to="/accident" replace />} />

        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<Navigate to="/admin/volunteers" replace />} />
          <Route path="hubs" element={<HubsPage />} />
          <Route path="volunteers" element={<VolunteersPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}
