import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../../app/AuthProvider';

const BASE_NAV_ITEMS = [
  { to: '/', label: 'Dashboard' },
  { to: '/vehicles', label: 'Vehicles' },
  { to: '/drivers', label: 'Drivers' },
  { to: '/deliveries', label: 'Deliveries' },
  { to: '/tracking', label: 'Tracking' },
  { to: '/routes', label: 'Route Planning' },
  { to: '/fuel', label: 'Fuel Records' },
  { to: '/maintenance', label: 'Maintenance' },
];

export function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [loggingOut, setLoggingOut] = useState(false);

  const navItems =
    user?.role === 'ADMIN'
      ? [...BASE_NAV_ITEMS, { to: '/users', label: 'Users' }]
      : BASE_NAV_ITEMS;

  async function handleLogout() {
    setLoggingOut(true);
    try {
      await logout();
      navigate('/login', { replace: true });
    } finally {
      setLoggingOut(false);
    }
  }

  return (
    <div className="app-shell">
      <aside className="sidebar" aria-label="Primary navigation">
        <div className="brand">
          <span className="brand-title">Smart Fleet MVP</span>
          <span className="brand-subtitle">Logistics Operations</span>
        </div>
        <nav className="nav-list">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) =>
                isActive ? 'nav-link nav-link-active' : 'nav-link'
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
      </aside>
      <div className="main-area">
        <header className="topbar">
          <span className="topbar-title">Smart Fleet Management &amp; Logistics Optimization</span>
          <div className="topbar-user">
            {user && (
              <>
                <span className="user-identity">
                  {user.name} <span className="muted">({user.email})</span>
                </span>
                <span className="topbar-badge">{user.role}</span>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={handleLogout}
                  disabled={loggingOut}
                >
                  {loggingOut ? 'Signing out...' : 'Logout'}
                </button>
              </>
            )}
          </div>
        </header>
        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
