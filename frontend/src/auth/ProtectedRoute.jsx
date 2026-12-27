import { Navigate, Outlet } from 'react-router';
import { useAuth } from './AuthContext.jsx';

// Hides pages the user cannot use. The real protection is in the backend.
export default function ProtectedRoute({ role }) {
  const { user } = useAuth();
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  if (role && user.role !== role) {
    return <Navigate to="/" replace />;
  }
  return <Outlet />;
}
