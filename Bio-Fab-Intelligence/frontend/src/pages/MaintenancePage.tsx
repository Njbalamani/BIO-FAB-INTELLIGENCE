import { useState } from 'react';
import { CheckCircle2, Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, patch, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Equipment, EquipmentMaintenance, MaintenanceStatus, MaintenanceType } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, StatCard, statusTone } from '../components/ui';
import { fmtDate, fmtNum, relId } from '../lib/format';

const types: MaintenanceType[] = ['PREVENTIVE', 'CORRECTIVE', 'CALIBRATION', 'INSPECTION'];

export default function MaintenancePage() {
  const { hasRole } = useAuth();
  const summary = useApi<{ scheduled: number; inProgress: number; completed: number; overdue: number; total: number }>(
    '/maintenance/summary'
  );
  const equipment = useApi<Equipment[]>('/equipment');
  const [statusFilter, setStatusFilter] = useState('');
  const { data, loading, error, reload } = useApi<EquipmentMaintenance[]>(
    '/maintenance',
    statusFilter ? { status: statusFilter } : undefined
  );
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState({
    equipmentId: '',
    type: 'PREVENTIVE' as MaintenanceType,
    title: '',
    description: '',
    scheduledDate: new Date().toISOString().slice(0, 16),
  });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canCreate = hasRole('ADMIN', 'MANAGER');
  const canComplete = hasRole('ADMIN', 'MANAGER', 'OPERATOR');

  const save = async () => {
    setBusy(true);
    setErr(null);
    try {
      await post('/maintenance', {
        equipmentId: Number(form.equipmentId),
        type: form.type,
        title: form.title,
        description: form.description,
        scheduledDate: new Date(form.scheduledDate).toISOString(),
        status: 'SCHEDULED',
      });
      setModal(false);
      await reload();
      await summary.reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const complete = async (m: EquipmentMaintenance) => {
    try {
      await patch(`/maintenance/${m.id}/complete`);
      await reload();
      await summary.reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const equipmentName = (id: number | null) => equipment.data?.find((e) => e.id === id)?.name ?? (id ? `#${id}` : '—');

  return (
    <div>
      <PageHeader
        title="Maintenance"
        subtitle="Scheduled and completed maintenance activities."
        actions={
          canCreate && (
            <button className="btn-primary" onClick={() => { setErr(null); setModal(true); }}>
              <Plus className="h-4 w-4" /> Schedule maintenance
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}

      <div className="mb-4 grid grid-cols-2 gap-4 md:grid-cols-5">
        <StatCard label="Scheduled" value={summary.data?.scheduled ?? '—'} tone="blue" />
        <StatCard label="In progress" value={summary.data?.inProgress ?? '—'} tone="amber" />
        <StatCard label="Completed" value={summary.data?.completed ?? '—'} tone="green" />
        <StatCard label="Overdue" value={summary.data?.overdue ?? '—'} tone="red" />
        <StatCard label="Total" value={summary.data?.total ?? '—'} />
      </div>

      <div className="mb-4">
        <select className="input w-52" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
          <option value="">All statuses</option>
          {['SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'OVERDUE', 'CANCELLED'].map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
      </div>

      <Card className="overflow-hidden">
        {loading ? (
          <Spinner />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Title</th>
                  <th className="th">Equipment</th>
                  <th className="th">Type</th>
                  <th className="th">Status</th>
                  <th className="th">Scheduled</th>
                  <th className="th">Completed</th>
                  <th className="th">Cost</th>
                  <th className="th text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((m) => (
                  <tr key={m.id}>
                    <td className="td font-medium">{m.title}</td>
                    <td className="td">{equipmentName(relId(m.equipment))}</td>
                    <td className="td text-xs">{m.type}</td>
                    <td className="td"><Badge tone={statusTone(m.status)}>{m.status}</Badge></td>
                    <td className="td text-xs">{fmtDate(m.scheduledDate)}</td>
                    <td className="td text-xs">{fmtDate(m.completedDate)}</td>
                    <td className="td">{fmtNum(m.cost, 2)}</td>
                    <td className="td text-right">
                      {canComplete && m.status !== 'COMPLETED' && (
                        <button className="btn-secondary" onClick={() => complete(m)}>
                          <CheckCircle2 className="h-4 w-4" /> Complete
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
                {data?.length === 0 && (
                  <tr>
                    <td className="td text-slate-500" colSpan={8}>
                      No maintenance records.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <Modal
        open={modal}
        title="Schedule maintenance"
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>Cancel</button>
            <button className="btn-primary" disabled={busy} onClick={save}>{busy ? 'Saving…' : 'Schedule'}</button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div>
          <label className="label">Equipment</label>
          <select className="input" value={form.equipmentId} onChange={(e) => setForm({ ...form, equipmentId: e.target.value })}>
            <option value="">Select…</option>
            {equipment.data?.map((e) => (
              <option key={e.id} value={e.id}>
                {e.name} ({e.assetTag})
              </option>
            ))}
          </select>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label">Type</label>
            <select className="input" value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value as MaintenanceType })}>
              {types.map((t) => (
                <option key={t}>{t}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Scheduled date</label>
            <input
              className="input"
              type="datetime-local"
              value={form.scheduledDate}
              onChange={(e) => setForm({ ...form, scheduledDate: e.target.value })}
            />
          </div>
        </div>
        <div>
          <label className="label">Title</label>
          <input className="input" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
        </div>
        <div>
          <label className="label">Description</label>
          <textarea className="input" rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </div>
      </Modal>
    </div>
  );
}
