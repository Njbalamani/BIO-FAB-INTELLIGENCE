import { useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { get, getErrorMessage, put } from '../lib/api';
import type { UserDto } from '../lib/types';
import { Badge, Card, ErrorBanner, PageHeader } from '../components/ui';

export default function ProfilePage() {
  const { user, refreshMe } = useAuth();
  const [form, setForm] = useState({ email: '', fullName: '', department: '', phone: '' });
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  useEffect(() => {
    get<UserDto>('/users/me')
      .then((u) =>
        setForm({
          email: u.email ?? '',
          fullName: u.fullName ?? '',
          department: u.department ?? '',
          phone: u.phone ?? '',
        })
      )
      .catch((e) => setError(getErrorMessage(e)))
      .finally(() => setLoading(false));
  }, []);

  const save = async () => {
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      await put<UserDto>('/users/me', form);
      await refreshMe();
      setSuccess('Profile updated.');
    } catch (e) {
      setError(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      <PageHeader title="Profile" subtitle="Manage your account details." />
      {error && <ErrorBanner message={error} />}
      {success && (
        <div className="mb-4 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">{success}</div>
      )}
      <div className="grid gap-4 xl:grid-cols-3">
        <Card className="p-5">
          <p className="text-sm font-semibold text-slate-700">Account</p>
          <dl className="mt-3 space-y-2 text-sm">
            <Row label="Username" value={user?.username ?? '—'} />
            <Row label="Status" value={user?.enabled ? 'Enabled' : 'Disabled'} />
            <div>
              <dt className="text-slate-500">Roles</dt>
              <dd className="mt-1 flex flex-wrap gap-1">
                {user?.roles.map((r) => (
                  <Badge key={r} tone="blue">
                    {r.replace(/^ROLE_/, '')}
                  </Badge>
                ))}
              </dd>
            </div>
          </dl>
        </Card>

        <Card className="p-5 xl:col-span-2">
          <p className="text-sm font-semibold text-slate-700">Edit details</p>
          {loading ? (
            <p className="mt-3 text-sm text-slate-500">Loading…</p>
          ) : (
            <div className="mt-3 grid grid-cols-2 gap-3">
              <F label="Email" value={form.email} onChange={(v) => setForm({ ...form, email: v })} />
              <F label="Full name" value={form.fullName} onChange={(v) => setForm({ ...form, fullName: v })} />
              <F label="Department" value={form.department} onChange={(v) => setForm({ ...form, department: v })} />
              <F label="Phone" value={form.phone} onChange={(v) => setForm({ ...form, phone: v })} />
            </div>
          )}
          <button className="btn-primary mt-4" disabled={busy} onClick={save}>
            {busy ? 'Saving…' : 'Save changes'}
          </button>
        </Card>
      </div>
    </div>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between">
      <dt className="text-slate-500">{label}</dt>
      <dd className="font-medium text-slate-800">{value}</dd>
    </div>
  );
}

function F({ label, value, onChange }: { label: string; value: string; onChange: (v: string) => void }) {
  return (
    <div>
      <label className="label">{label}</label>
      <input className="input" value={value} onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}
