import { useState } from 'react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, patch } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { PageResponse, UserDto } from '../lib/types';
import { Badge, Card, ErrorBanner, PageHeader, Pagination, Spinner } from '../components/ui';

const ALL_ROLES = ['ADMIN', 'MANAGER', 'OPERATOR', 'ANALYST', 'VIEWER'];

export default function UsersPage() {
  const { hasRole } = useAuth();
  const [page, setPage] = useState(0);
  const [q, setQ] = useState('');
  const search = q.trim();
  const { data, loading, error, reload } = useApi<PageResponse<UserDto>>('/users', {
    page,
    size: 20,
    ...(search ? { q: search } : {}),
  });
  const [err, setErr] = useState<string | null>(null);
  const isAdmin = hasRole('ADMIN');

  const editRoles = async (user: UserDto) => {
    const current = user.roles.map((r) => r.replace(/^ROLE_/, '')).join(',');
    const input = prompt(`Roles for ${user.username} (comma-separated: ${ALL_ROLES.join(', ')})`, current);
    if (input === null) return;
    const roles = input
      .split(',')
      .map((r) => r.trim().toUpperCase())
      .filter((r) => ALL_ROLES.includes(r));
    if (roles.length === 0) {
      alert('No valid roles selected.');
      return;
    }
    setErr(null);
    try {
      await patch(`/admin/users/${user.id}/roles`, { roles });
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    }
  };

  const toggleEnabled = async (user: UserDto) => {
    setErr(null);
    try {
      await patch(`/admin/users/${user.id}/enabled?enabled=${!user.enabled}`);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    }
  };

  return (
    <div>
      <PageHeader title="Users" subtitle="Accounts and role assignments." />
      {(error || err) && <ErrorBanner message={error || err || ''} />}
      <div className="mb-4">
        <input
          className="input w-72"
          placeholder="Search username or email…"
          value={q}
          onChange={(e) => { setQ(e.target.value); setPage(0); }}
        />
      </div>
      <Card className="overflow-hidden">
        {loading ? (
          <Spinner />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50">
                  <tr>
                    <th className="th">Username</th>
                    <th className="th">Full name</th>
                    <th className="th">Email</th>
                    <th className="th">Department</th>
                    <th className="th">Roles</th>
                    <th className="th">Status</th>
                    {isAdmin && <th className="th text-right">Admin actions</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data?.content.map((u) => (
                    <tr key={u.id}>
                      <td className="td font-mono text-xs">{u.username}</td>
                      <td className="td">{u.fullName || '—'}</td>
                      <td className="td text-xs">{u.email}</td>
                      <td className="td text-xs">{u.department || '—'}</td>
                      <td className="td">
                        <div className="flex flex-wrap gap-1">
                          {u.roles.map((r) => (
                            <Badge key={r} tone="blue">
                              {r.replace(/^ROLE_/, '')}
                            </Badge>
                          ))}
                        </div>
                      </td>
                      <td className="td">
                        <Badge tone={u.enabled ? 'green' : 'red'}>{u.enabled ? 'ENABLED' : 'DISABLED'}</Badge>
                      </td>
                      {isAdmin && (
                        <td className="td">
                          <div className="flex justify-end gap-2">
                            <button className="btn-secondary py-1 text-xs" onClick={() => editRoles(u)}>
                              Roles
                            </button>
                            <button className="btn-secondary py-1 text-xs" onClick={() => toggleEnabled(u)}>
                              {u.enabled ? 'Disable' : 'Enable'}
                            </button>
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                  {data?.content.length === 0 && (
                    <tr>
                      <td className="td text-slate-500" colSpan={7}>
                        No users found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <Pagination page={data?.page ?? 0} totalPages={data?.totalPages ?? 0} onChange={setPage} />
          </>
        )}
      </Card>
    </div>
  );
}
