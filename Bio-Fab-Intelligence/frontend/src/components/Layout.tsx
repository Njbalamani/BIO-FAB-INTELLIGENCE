import { useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Building2,
  GitBranch,
  FlaskConical,
  Beaker,
  Boxes,
  Package,
  Gauge,
  ClipboardCheck,
  AlertTriangle,
  Wrench,
  CalendarClock,
  Radio,
  Activity,
  ShieldAlert,
  Bell,
  BarChart3,
  BrainCircuit,
  Server,
  Users,
  UserCircle,
  LogOut,
  Menu,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { get } from '../lib/api';

interface NavItem {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  roles?: string[];
}

const groups: { title: string; items: NavItem[] }[] = [
  {
    title: 'Overview',
    items: [
      { to: '/', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/analytics', label: 'Analytics', icon: BarChart3 },
      { to: '/ai', label: 'AI Insights', icon: BrainCircuit },
    ],
  },
  {
    title: 'Production',
    items: [
      { to: '/facilities', label: 'Facilities', icon: Building2 },
      { to: '/production-lines', label: 'Production Lines', icon: GitBranch },
      { to: '/bioreactors', label: 'Bioreactors', icon: FlaskConical },
      { to: '/fermentation', label: 'Fermentation', icon: Beaker },
      { to: '/batches', label: 'Batches', icon: Boxes },
      { to: '/materials', label: 'Materials', icon: Package },
    ],
  },
  {
    title: 'Quality & Process',
    items: [
      { to: '/process-parameters', label: 'Process Parameters', icon: Gauge },
      { to: '/quality', label: 'Quality', icon: ClipboardCheck },
      { to: '/deviations', label: 'Deviations', icon: AlertTriangle },
      { to: '/contamination', label: 'Contamination', icon: ShieldAlert },
    ],
  },
  {
    title: 'Assets & Telemetry',
    items: [
      { to: '/equipment', label: 'Equipment', icon: Wrench },
      { to: '/maintenance', label: 'Maintenance', icon: CalendarClock },
      { to: '/sensors', label: 'Sensors', icon: Radio },
      { to: '/telemetry', label: 'Telemetry', icon: Activity },
      { to: '/infrastructure', label: 'Linux Infra', icon: Server },
    ],
  },
  {
    title: 'Account',
    items: [
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/users', label: 'Users', icon: Users, roles: ['ADMIN', 'MANAGER'] },
      { to: '/profile', label: 'Profile', icon: UserCircle },
    ],
  },
];

export default function Layout() {
  const { user, logout, hasRole } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    get<{ count: number }>('/notifications/unread-count')
      .then((r) => setUnread(r.count))
      .catch(() => setUnread(0));
  }, []);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="flex min-h-screen">
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 overflow-y-auto border-r border-slate-800 bg-slate-900 text-slate-300 transition-transform lg:static lg:translate-x-0 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex items-center gap-2 px-5 py-5">
          <FlaskConical className="h-7 w-7 text-brand-400" />
          <div>
            <p className="text-sm font-bold text-white">BioFab Intelligence</p>
            <p className="text-xs text-slate-400">Biomanufacturing Platform</p>
          </div>
        </div>
        <nav className="space-y-5 px-3 pb-8">
          {groups.map((group) => {
            const items = group.items.filter((i) => !i.roles || hasRole(...i.roles));
            if (items.length === 0) return null;
            return (
              <div key={group.title}>
                <p className="px-3 pb-1 text-[10px] font-bold uppercase tracking-wider text-slate-500">{group.title}</p>
                {items.map((item) => (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.to === '/'}
                    onClick={() => setOpen(false)}
                    className={({ isActive }) =>
                      `flex items-center gap-2 rounded-lg px-3 py-2 text-sm transition-colors ${
                        isActive ? 'bg-brand-600 text-white' : 'hover:bg-slate-800 hover:text-white'
                      }`
                    }
                  >
                    <item.icon className="h-4 w-4" />
                    {item.label}
                    {item.to === '/notifications' && unread > 0 && (
                      <span className="ml-auto rounded-full bg-rose-500 px-1.5 text-[10px] font-bold text-white">
                        {unread}
                      </span>
                    )}
                  </NavLink>
                ))}
              </div>
            );
          })}
        </nav>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-3 border-b border-slate-200 bg-white/90 px-4 backdrop-blur lg:px-6">
          <div className="flex items-center gap-3">
            <button className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden" onClick={() => setOpen((o) => !o)}>
              <Menu className="h-5 w-5" />
            </button>
            <span className="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-700">
              SYNTHETIC / SIMULATED DATA — not for clinical or GMP use
            </span>
          </div>
          <div className="flex items-center gap-3">
            <div className="text-right">
              <p className="text-sm font-semibold text-slate-800">{user?.fullName || user?.username}</p>
              <p className="text-xs text-slate-500">{user?.roles.map((r) => r.replace(/^ROLE_/, '')).join(', ')}</p>
            </div>
            <button className="rounded-lg p-2 text-slate-600 hover:bg-slate-100" onClick={handleLogout} title="Sign out">
              <LogOut className="h-5 w-5" />
            </button>
          </div>
        </header>
        <main className="flex-1 overflow-x-hidden p-4 lg:p-6">
          <Outlet />
        </main>
        <footer className="border-t border-slate-200 px-6 py-3 text-center text-xs text-slate-400">
          BioFab Intelligence — demonstration platform. All AI outputs are model estimates on synthetic data.
        </footer>
      </div>
      {open && <div className="fixed inset-0 z-30 bg-slate-900/30 lg:hidden" onClick={() => setOpen(false)} />}
    </div>
  );
}
