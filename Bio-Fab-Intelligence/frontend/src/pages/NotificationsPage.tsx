import { useState } from 'react';
import { CheckCheck } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, patch } from '../lib/api';
import type { AppNotification, PageResponse } from '../lib/types';
import { Badge, Card, ErrorBanner, PageHeader, Pagination, Spinner, statusTone } from '../components/ui';
import { fmtDate } from '../lib/format';

export default function NotificationsPage() {
  const [page, setPage] = useState(0);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const { data, loading, error, reload } = useApi<PageResponse<AppNotification>>('/notifications', {
    page,
    size: 20,
    ...(unreadOnly ? { unread: true } : {}),
  });
  const [err, setErr] = useState<string | null>(null);

  const markRead = async (n: AppNotification) => {
    setErr(null);
    try {
      await patch(`/notifications/${n.id}/read`);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    }
  };

  const markAll = async () => {
    setErr(null);
    try {
      await patch('/notifications/read-all');
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    }
  };

  return (
    <div>
      <PageHeader
        title="Notifications"
        subtitle="Your operational notifications."
        actions={
          <>
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={unreadOnly} onChange={(e) => { setUnreadOnly(e.target.checked); setPage(0); }} />
              Unread only
            </label>
            <button className="btn-secondary" onClick={markAll}>
              <CheckCheck className="h-4 w-4" /> Mark all read
            </button>
          </>
        }
      />
      {(error || err) && <ErrorBanner message={error || err || ''} />}
      <Card className="overflow-hidden">
        {loading ? (
          <Spinner />
        ) : data?.content.length === 0 ? (
          <div className="p-8 text-center text-sm text-slate-500">No notifications.</div>
        ) : (
          <>
            <ul className="divide-y divide-slate-100">
              {data?.content.map((n) => (
                <li key={n.id} className={`px-4 py-3 ${n.read ? '' : 'bg-brand-50/40'}`}>
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <Badge tone={statusTone(n.severity === 'INFO' ? 'ACTIVE' : n.severity)}>{n.severity}</Badge>
                        <p className="text-sm font-semibold text-slate-800">{n.title}</p>
                        {!n.read && <span className="h-2 w-2 rounded-full bg-rose-500" />}
                      </div>
                      {n.message && <p className="mt-1 text-sm text-slate-600">{n.message}</p>}
                      <p className="mt-1 text-xs text-slate-400">{fmtDate(n.createdAt)}</p>
                    </div>
                    {!n.read && (
                      <button className="btn-secondary" onClick={() => markRead(n)}>
                        Mark read
                      </button>
                    )}
                  </div>
                </li>
              ))}
            </ul>
            <Pagination page={data?.page ?? 0} totalPages={data?.totalPages ?? 0} onChange={setPage} />
          </>
        )}
      </Card>
    </div>
  );
}
