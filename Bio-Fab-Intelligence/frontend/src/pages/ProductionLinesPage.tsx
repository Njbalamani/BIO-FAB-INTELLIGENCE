import { useState } from 'react';
import { Pencil, Plus, Trash2 } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { del, getErrorMessage, post, put } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Facility, ProductionLine } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, statusTone } from '../components/ui';
import { relId } from '../lib/format';

const empty = { code: '', name: '', facilityId: '', status: 'IDLE', capacityUnitsPerDay: '', description: '', scheduleNotes: '' };

export default function ProductionLinesPage() {
  const { hasRole } = useAuth();
  const facilities = useApi<Facility[]>('/facilities');
  const [facilityFilter, setFacilityFilter] = useState('');
  const { data, loading, error, reload } = useApi<ProductionLine[]>(
    '/production-lines',
    facilityFilter ? { facilityId: facilityFilter } : undefined
  );
  const [modal, setModal] = useState(false);
  const [editing, setEditing] = useState<ProductionLine | null>(null);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canEdit = hasRole('ADMIN', 'MANAGER');

  const openCreate = () => {
    setEditing(null);
    setForm({ ...empty, facilityId: facilities.data?.[0]?.id?.toString() ?? '' });
    setErr(null);
    setModal(true);
  };
  const openEdit = (pl: ProductionLine) => {
    setEditing(pl);
    setForm({
      code: pl.code,
      name: pl.name,
      facilityId: relId(pl.facility)?.toString() ?? '',
      status: pl.status,
      capacityUnitsPerDay: pl.capacityUnitsPerDay?.toString() ?? '',
      description: pl.description ?? '',
      scheduleNotes: pl.scheduleNotes ?? '',
    });
    setErr(null);
    setModal(true);
  };

  const save = async () => {
    setBusy(true);
    setErr(null);
    const payload = {
      ...form,
      facilityId: Number(form.facilityId),
      capacityUnitsPerDay: form.capacityUnitsPerDay === '' ? null : Number(form.capacityUnitsPerDay),
    };
    try {
      if (editing) await put<ProductionLine>(`/production-lines/${editing.id}`, payload);
      else await post<ProductionLine>('/production-lines', payload);
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const remove = async (pl: ProductionLine) => {
    if (!confirm(`Delete production line ${pl.name}?`)) return;
    try {
      await del(`/production-lines/${pl.id}`);
      await reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const facilityName = (id: number | null) => facilities.data?.find((f) => f.id === id)?.name ?? `#${id}`;

  return (
    <div>
      <PageHeader
        title="Production Lines"
        subtitle="Process lines grouped by facility."
        actions={
          canEdit && (
            <button className="btn-primary" onClick={openCreate}>
              <Plus className="h-4 w-4" /> New line
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}
      <div className="mb-4">
        <select className="input w-64" value={facilityFilter} onChange={(e) => setFacilityFilter(e.target.value)}>
          <option value="">All facilities</option>
          {facilities.data?.map((f) => (
            <option key={f.id} value={f.id}>
              {f.name}
            </option>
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
                  <th className="th">Code</th>
                  <th className="th">Name</th>
                  <th className="th">Facility</th>
                  <th className="th">Status</th>
                  <th className="th">Units/day</th>
                  {canEdit && <th className="th text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((pl) => (
                  <tr key={pl.id}>
                    <td className="td font-mono text-xs">{pl.code}</td>
                    <td className="td font-medium">{pl.name}</td>
                    <td className="td">{facilityName(relId(pl.facility))}</td>
                    <td className="td">
                      <Badge tone={statusTone(pl.status)}>{pl.status}</Badge>
                    </td>
                    <td className="td">{pl.capacityUnitsPerDay ?? '—'}</td>
                    {canEdit && (
                      <td className="td">
                        <div className="flex justify-end gap-2">
                          <button className="rounded p-1.5 text-slate-500 hover:bg-slate-100" onClick={() => openEdit(pl)}>
                            <Pencil className="h-4 w-4" />
                          </button>
                          {hasRole('ADMIN') && (
                            <button className="rounded p-1.5 text-rose-500 hover:bg-rose-50" onClick={() => remove(pl)}>
                              <Trash2 className="h-4 w-4" />
                            </button>
                          )}
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
                {data?.length === 0 && (
                  <tr>
                    <td className="td text-slate-500" colSpan={6}>
                      No production lines.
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
        title={editing ? 'Edit production line' : 'New production line'}
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>
              Cancel
            </button>
            <button className="btn-primary" disabled={busy} onClick={save}>
              {busy ? 'Saving…' : 'Save'}
            </button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div className="grid grid-cols-2 gap-3">
          <Field label="Code" value={form.code} onChange={(v) => setForm({ ...form, code: v })} />
          <Field label="Name" value={form.name} onChange={(v) => setForm({ ...form, name: v })} />
          <div>
            <label className="label">Facility</label>
            <select className="input" value={form.facilityId} onChange={(e) => setForm({ ...form, facilityId: e.target.value })}>
              <option value="">Select…</option>
              {facilities.data?.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Status</label>
            <select className="input" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              {['RUNNING', 'IDLE', 'MAINTENANCE', 'STOPPED'].map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </div>
          <Field
            label="Units/day"
            type="number"
            value={form.capacityUnitsPerDay}
            onChange={(v) => setForm({ ...form, capacityUnitsPerDay: v })}
          />
        </div>
        <div>
          <label className="label">Description</label>
          <textarea className="input" rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </div>
      </Modal>
    </div>
  );
}

function Field({ label, value, onChange, type = 'text' }: { label: string; value: string; onChange: (v: string) => void; type?: string }) {
  return (
    <div>
      <label className="label">{label}</label>
      <input className="input" type={type} value={value} onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}
