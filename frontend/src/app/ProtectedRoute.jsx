import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { ErrorState } from '../components/common/ErrorState';
import { LoadingState } from '../components/common/LoadingState';
import { useAuth } from './AuthProvider';

export function ProtectedRoute({ allowedRoles }) {
  const { user, initializing } = useAuth();
  const location = useLocation();

  if (initializing) {
    return (
      <div className="auth-loading-shell">
        <LoadingState message="Verifying your session..." />
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return (
      <section className="page-section">
        <ErrorState
          title="Access forbidden"
          message="Your role does not have permission to access this screen."
        />
      </section>
    );
  }

  return <Outlet />;
}
