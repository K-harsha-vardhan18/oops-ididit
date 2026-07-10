import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { HomePage } from './pages/HomePage'
import { AdminLayout } from './pages/admin/AdminLayout'
import { DashboardPage } from './pages/admin/DashboardPage'
import { HubsPage } from './pages/admin/HubsPage'
import { VolunteersPage } from './pages/admin/VolunteersPage'
import { RequestPage } from './pages/user/RequestPage'
import { RequestStatusPage } from './pages/user/RequestStatusPage'
import { VolunteerSelectPage } from './pages/volunteer/VolunteerSelectPage'
import { OffersPage } from './pages/volunteer/OffersPage'
import { ActiveAssignmentPage } from './pages/volunteer/ActiveAssignmentPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<HomePage />} />

        <Route path="/user/request" element={<RequestPage />} />
        <Route path="/user/status/:id" element={<RequestStatusPage />} />

        <Route path="/volunteer" element={<VolunteerSelectPage />} />
        <Route path="/volunteer/offers" element={<OffersPage />} />
        <Route
          path="/volunteer/active/:id"
          element={<ActiveAssignmentPage />}
        />

        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<Navigate to="/admin/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="hubs" element={<HubsPage />} />
          <Route path="volunteers" element={<VolunteersPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}
