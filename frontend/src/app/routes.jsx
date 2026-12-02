import { Route, Routes } from 'react-router-dom';
import { EmptyState } from '../components/common/EmptyState';
import { AppLayout } from '../components/layout/AppLayout';
import { LoginPage } from '../features/auth/LoginPage';
import { UsersPage } from '../features/auth/UsersPage';
import { DashboardPage } from '../features/dashboard/DashboardPage';
import { DeliveriesListPage } from '../features/deliveries/DeliveriesListPage';
import { DeliveryDetailsPage } from '../features/deliveries/DeliveryDetailsPage';
import { NewDeliveryPage } from '../features/deliveries/NewDeliveryPage';
import { DriverDetailsPage } from '../features/drivers/DriverDetailsPage';
import { DriverFormPage } from '../features/drivers/DriverFormPage';
import { DriversListPage } from '../features/drivers/DriversListPage';
import { FuelRecordsPage } from '../features/fuel/FuelRecordsPage';
import { MaintenancePage } from '../features/maintenance/MaintenancePage';
import { RoutePlanningPage } from '../features/routes/RoutePlanningPage';
import { TrackingPage } from '../features/tracking/TrackingPage';
import { VehicleDetailsPage } from '../features/vehicles/VehicleDetailsPage';
import { VehicleFormPage } from '../features/vehicles/VehicleFormPage';
import { VehiclesListPage } from '../features/vehicles/VehiclesListPage';
import { ProtectedRoute } from './ProtectedRoute';

function ModulePlaceholder({ title }) {
  return (
    <section className="page-section">
      <div className="page-header">
        <h1>{title}</h1>
      </div>
      <div className="card">
        <EmptyState
          title={`${title} module is not implemented yet`}
          description="This navigation placeholder will be implemented in its dedicated milestone."
        />
      </div>
    </section>
  );
}

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/vehicles" element={<VehiclesListPage />} />
          <Route path="/vehicles/new" element={<VehicleFormPage />} />
          <Route path="/vehicles/:id" element={<VehicleDetailsPage />} />
          <Route path="/vehicles/:id/edit" element={<VehicleFormPage />} />
          <Route path="/drivers" element={<DriversListPage />} />
          <Route path="/drivers/new" element={<DriverFormPage />} />
          <Route path="/drivers/:id" element={<DriverDetailsPage />} />
          <Route path="/drivers/:id/edit" element={<DriverFormPage />} />
          <Route path="/deliveries" element={<DeliveriesListPage />} />
          <Route path="/deliveries/new" element={<NewDeliveryPage />} />
          <Route path="/deliveries/:id" element={<DeliveryDetailsPage />} />
          <Route path="/tracking" element={<TrackingPage />} />
          <Route path="/routes" element={<RoutePlanningPage />} />
          <Route path="/fuel" element={<FuelRecordsPage />} />
          <Route path="/maintenance" element={<MaintenancePage />} />

          <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
            <Route path="/users" element={<UsersPage />} />
          </Route>

          <Route path="*" element={<ModulePlaceholder title="Page Not Found" />} />
        </Route>
      </Route>
    </Routes>
  );
}
