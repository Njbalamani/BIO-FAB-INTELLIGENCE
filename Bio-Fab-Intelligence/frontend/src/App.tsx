import { Navigate, Route, Routes } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useAuth } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import Layout from './components/Layout';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import AnalyticsPage from './pages/AnalyticsPage';
import AiInsightsPage from './pages/AiInsightsPage';
import FacilitiesPage from './pages/FacilitiesPage';
import ProductionLinesPage from './pages/ProductionLinesPage';
import BioreactorsPage from './pages/BioreactorsPage';
import FermentationPage from './pages/FermentationPage';
import BatchesPage from './pages/BatchesPage';
import MaterialsPage from './pages/MaterialsPage';
import ProcessParametersPage from './pages/ProcessParametersPage';
import QualityPage from './pages/QualityPage';
import DeviationsPage from './pages/DeviationsPage';
import ContaminationPage from './pages/ContaminationPage';
import EquipmentPage from './pages/EquipmentPage';
import MaintenancePage from './pages/MaintenancePage';
import SensorsPage from './pages/SensorsPage';
import TelemetryPage from './pages/TelemetryPage';
import InfrastructurePage from './pages/InfrastructurePage';
import NotificationsPage from './pages/NotificationsPage';
import UsersPage from './pages/UsersPage';
import ProfilePage from './pages/ProfilePage';

function RoleGuard({ roles, children }: { roles: string[]; children: ReactNode }) {
  const { hasRole } = useAuth();
  if (!hasRole(...roles)) return <Navigate to="/" replace />;
  return <>{children}</>;
}

function LoginGate() {
  const { user, loading } = useAuth();
  if (!loading && user) return <Navigate to="/" replace />;
  return <LoginPage />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginGate />} />
      <Route
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route index element={<DashboardPage />} />
        <Route path="analytics" element={<AnalyticsPage />} />
        <Route path="ai" element={<AiInsightsPage />} />
        <Route path="facilities" element={<FacilitiesPage />} />
        <Route path="production-lines" element={<ProductionLinesPage />} />
        <Route path="bioreactors" element={<BioreactorsPage />} />
        <Route path="fermentation" element={<FermentationPage />} />
        <Route path="batches" element={<BatchesPage />} />
        <Route path="materials" element={<MaterialsPage />} />
        <Route path="process-parameters" element={<ProcessParametersPage />} />
        <Route path="quality" element={<QualityPage />} />
        <Route path="deviations" element={<DeviationsPage />} />
        <Route path="contamination" element={<ContaminationPage />} />
        <Route path="equipment" element={<EquipmentPage />} />
        <Route path="maintenance" element={<MaintenancePage />} />
        <Route path="sensors" element={<SensorsPage />} />
        <Route path="telemetry" element={<TelemetryPage />} />
        <Route path="infrastructure" element={<InfrastructurePage />} />
        <Route path="notifications" element={<NotificationsPage />} />
        <Route
          path="users"
          element={
            <RoleGuard roles={['ADMIN', 'MANAGER']}>
              <UsersPage />
            </RoleGuard>
          }
        />
        <Route path="profile" element={<ProfilePage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
