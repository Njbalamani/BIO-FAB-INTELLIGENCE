import { useState, type FormEvent } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { FlaskConical, ShieldCheck, BrainCircuit, Activity } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getErrorMessage } from '../lib/api';

const demoAccounts = [
  { username: 'admin', password: 'Admin@12345', role: 'Administrator' },
  { username: 'manager', password: 'Manager@12345', role: 'Production Manager' },
  { username: 'operator', password: 'Operator@12345', role: 'Operator' },
  { username: 'analyst', password: 'Analyst@12345', role: 'Analyst' },
  { username: 'viewer', password: 'Viewer@12345', role: 'Viewer' },
];

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('Admin@12345');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(username.trim(), password);
      const from = (location.state as { from?: string } | null)?.from || '/';
      navigate(from, { replace: true });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      <div className="hidden flex-col justify-between bg-slate-900 p-10 text-slate-300 lg:flex">
        <div className="flex items-center gap-3">
          <FlaskConical className="h-9 w-9 text-brand-400" />
          <div>
            <p className="text-lg font-bold text-white">BioFab Intelligence</p>
            <p className="text-sm text-slate-400">Biomanufacturing intelligence platform</p>
          </div>
        </div>
        <div className="space-y-6">
          <h1 className="text-3xl font-bold leading-tight text-white">
            Monitor, analyze and predict bioprocess outcomes end-to-end.
          </h1>
          <ul className="space-y-4 text-sm">
            <li className="flex items-start gap-3">
              <Activity className="mt-0.5 h-5 w-5 text-brand-400" />
              <span>Real-time fermentation & telemetry analytics with time-series ingestion.</span>
            </li>
            <li className="flex items-start gap-3">
              <BrainCircuit className="mt-0.5 h-5 w-5 text-brand-400" />
              <span>ML-driven yield, quality, equipment and anomaly insights with explanations.</span>
            </li>
            <li className="flex items-start gap-3">
              <ShieldCheck className="mt-0.5 h-5 w-5 text-brand-400" />
              <span>Role-based access control, audit logging and Linux infrastructure monitoring.</span>
            </li>
          </ul>
        </div>
        <p className="text-xs text-slate-500">
          Demonstration platform with synthetic/simulated data. Not validated for GMP or clinical use.
        </p>
      </div>

      <div className="flex items-center justify-center bg-slate-100 p-6">
        <div className="w-full max-w-md">
          <div className="card p-8">
            <div className="mb-6 flex items-center gap-2 lg:hidden">
              <FlaskConical className="h-7 w-7 text-brand-600" />
              <p className="text-lg font-bold text-slate-900">BioFab Intelligence</p>
            </div>
            <h2 className="text-2xl font-bold text-slate-900">Sign in</h2>
            <p className="mt-1 text-sm text-slate-500">Use a demo account or your credentials.</p>
            {error && (
              <div className="mt-4 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">{error}</div>
            )}
            <form className="mt-5 space-y-4" onSubmit={submit}>
              <div>
                <label className="label" htmlFor="username">
                  Username
                </label>
                <input
                  id="username"
                  className="input"
                  value={username}
                  autoComplete="username"
                  onChange={(e) => setUsername(e.target.value)}
                  required
                />
              </div>
              <div>
                <label className="label" htmlFor="password">
                  Password
                </label>
                <input
                  id="password"
                  type="password"
                  className="input"
                  value={password}
                  autoComplete="current-password"
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>
              <button type="submit" className="btn-primary w-full" disabled={busy}>
                {busy ? 'Signing in…' : 'Sign in'}
              </button>
            </form>
          </div>

          <div className="card mt-4 p-4">
            <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Demo accounts</p>
            <div className="grid gap-1 text-xs">
              {demoAccounts.map((a) => (
                <button
                  key={a.username}
                  className="flex items-center justify-between rounded px-2 py-1 text-left hover:bg-slate-50"
                  onClick={() => {
                    setUsername(a.username);
                    setPassword(a.password);
                  }}
                >
                  <span className="font-mono text-slate-700">{a.username}</span>
                  <span className="text-slate-400">{a.role}</span>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
