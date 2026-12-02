import { useEffect, useMemo, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../app/AuthProvider';
import { NavIcon } from '../common/NavIcon';
import { StatusBadge } from '../common/StatusBadge';

const BASE_NAV_GROUPS = [
  {
    title: 'Operations',
    items: [
      { to: '/', label: 'Dashboard', icon: 'dashboard', end: true },
      { to: '/deliveries', label: 'Deliveries', icon: 'deliveries' },
    ],
  },
  {
    title: 'Tracking & Routing',
    items: [
      { to: '/tracking', label: 'Tracking', icon: 'tracking' },
      { to: '/routes', label: 'Route Planning', icon: 'routes' },
    ],
  },
  {
    title: 'Fleet Assets',
    items: [
      { to: '/vehicles', label: 'Vehicles', icon: 'vehicles' },
      { to: '/drivers', label: 'Drivers', icon: 'drivers' },
      { to: '/fuel', label: 'Fuel Records', icon: 'fuel' },
      { to: '/maintenance', label: 'Maintenance', icon: 'maintenance' },
    ],
  },
];

const ROUTE_TITLES = [
  { match: (p) => p === '/', label: 'Fleet Command Center' },
  { match: (p) => p.startsWith('/vehicles'), label: 'Vehicle Management' },
  { match: (p) => p.startsWith('/drivers'), label: 'Driver Management' },
  { match: (p) => p.startsWith('/deliveries'), label: 'Delivery Operations' },
  { match: (p) => p.startsWith('/tracking'), label: 'Vehicle Location Tracking' },
  { match: (p) => p.startsWith('/routes'), label: 'Route Planning' },
  { match: (p) => p.startsWith('/fuel'), label: 'Fuel Monitoring & Mileage' },
  { match: (p) => p.startsWith('/maintenance'), label: 'Maintenance & Service Reminders' },
  { match: (p) => p.startsWith('/users'), label: 'User Access Management' },
];

export function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [loggingOut, setLoggingOut] = useState(false);
  const [navOpen, setNavOpen] = useState(false);

  const navGroups = useMemo(() => {
    if (user?.role !== 'ADMIN') {
      return BASE_NAV_GROUPS;
    }
    return [
      ...BASE_NAV_GROUPS,
      {
        title: 'Administration',
        items: [{ to: '/users', label: 'Users', icon: 'users' }],
      },
    ];
  }, [user?.role]);

  const currentSectionTitle = useMemo(() => {
    const matched = ROUTE_TITLES.find((entry) => entry.match(location.pathname));
    return matched ? matched.label : 'Smart Fleet Management';
  }, [location.pathname]);

  useEffect(() => {
    setNavOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    if (!navOpen) {
      return undefined;
    }
    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        setNavOpen(false);
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [navOpen]);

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
      {navOpen && (
        <button
          type="button"
          className="sidebar-backdrop"
          aria-label="Close navigation menu"
          onClick={() => setNavOpen(false)}
        />
      )}

      <aside
        id="command-sidebar"
        className={`sidebar ${navOpen ? 'sidebar-open' : ''}`}
        aria-label="Primary navigation"
      >
        <div className="brand-row">
          <div className="brand">
            <span className="brand-mark" aria-hidden="true">
              SF
            </span>
            <div>
              <span className="brand-title">Smart Fleet</span>
              <span className="brand-subtitle">Command Center</span>
            </div>
          </div>
          <button
            type="button"
            className="btn btn-ghost btn-sm sidebar-close-btn"
            aria-label="Close navigation"
            onClick={() => setNavOpen(false)}
          >
            <NavIcon name="close" size={16} />
          </button>
        </div>

        <nav className="nav-list">
          {navGroups.map((group) => (
            <div key={group.title} className="nav-group">
              <div className="nav-group-label">{group.title}</div>
              {group.items.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={Boolean(item.end)}
                  className={({ isActive }) =>
                    isActive ? 'nav-link nav-link-active' : 'nav-link'
                  }
                >
                  <NavIcon name={item.icon} size={16} />
                  <span>{item.label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="btn btn-secondary btn-sm sidebar-toggle-btn"
              aria-label="Open navigation menu"
              aria-expanded={navOpen}
              aria-controls="command-sidebar"
              onClick={() => setNavOpen((open) => !open)}
            >
              <NavIcon name="menu" size={16} />
            </button>
            <div className="topbar-breadcrumb">
              <span className="topbar-system">Fleet Operations</span>
              <span className="topbar-sep" aria-hidden="true">
                /
              </span>
              <span className="topbar-title">{currentSectionTitle}</span>
            </div>
          </div>

          <div className="topbar-user">
            {user && (
              <>
                <div className="user-identity">
                  <span className="user-name">{user.name}</span>
                  <span className="user-email muted">({user.email})</span>
                </div>
                <StatusBadge status={user.role} showDot={false} />
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={handleLogout}
                  disabled={loggingOut}
                >
                  <NavIcon name="logout" size={14} />
                  <span>{loggingOut ? 'Signing out...' : 'Logout'}</span>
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
