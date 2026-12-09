import { useState } from 'react';
import { Pencil, Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, post, put } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Equipment, EquipmentStatus, Facility } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, statusTone } from '../components/ui';
import { fmtNum, relId } from '../lib/format';

const empty = {
  assetTag: '',
  name: '',
  category: '',
  facilityId: '',
  status: 'OPERATIONAL' as EquipmentStatus,
  manufacturer: '',
  model: '',
  serialNumber: '',
  healthScore: '100',
  operatingHours: '',
};

const statuses: EquipmentStatus[] = ['OPERATIONAL', 'DEGRADED', 'FAULT', 'MAINTENANCE', 'RETIRED'];

export default function EquipmentPage() {
  const { hasRole } = useAuth();
  const facilities = useApi<Facility[]>('/facilities');
  const { data, loading, error, reload } = useApi<Equipment[]>('/equipment');
  const [modal, setModal] = useState(false);
  const [editing, setEditing] = useState<Equipment | null>(null);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canCreate = hasRole('ADMIN', 'MANAGER');
  const canEdit = hasRole('ADMIN', 'MANAGER', 'OPERATOR');

  const openCreate = () => {
    setEditing(null);
    setForm({ ...empty, facilityId: facilities.data?.[0]?.id?.toString() ?? '' });
    setErr(null);
    setModal(true);
  };
  const openEdit = (e: Equipment) => {
    setEditing(e);
    setForm({
      assetTag: e.assetTag,
      name: e.name,
      category: e.category ?? '',
      facilityId: relId(e.facility)?.toString() ?? '',
      status: e.status,
      manufacturer: e.manufacturer ?? '',
      model: e.model ?? '',
      serialNumber: e.serialNumber ?? '',
      healthScore: e.healthScore?.toString() ?? '',
      operatingHours: e.operatingHours?.toString() ?? '',
    });
    setErr(null);
    setModal(true);
  };

  const save = async () => {
    setBusy(true);
    setErr(null);
    const num = (v: string) => (v === '' ? null : Number(v));
    try {
      const payload = {
        ...form,
        facilityId: form.facilityId ? Number(form.facilityId) : null,
        healthScore: num(form.healthScore),
        operatingHours: num(form.operatingHours),
      };
      if (editing) await put<Equipment>(`/equipment/${editing.id}`, payload);
      else await post<Equipment>('/equipment', payload);
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const facilityName = (id: number | null) => facilities.data?.find((f) => f.id === id)?.name ?? (id ? `#${id}` : '—');

  return (
    <div>
      <PageHeader
        title="Equipment"
        subtitle="Asset registry with health scores and operational status."
        actions={
          canCreate && (
            <button className="btn-primary" onClick={openCreate}>
              <Plus className="h-4 w-4" /> New equipment
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}
      <Card className="overflow-hidden">
        {loading ? (
          <Spinner />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Asset tag</th>
                  <th className="th">Name</th>
                  <th className="th">Category</th>
                  <th className="th">Facility</th>
                  <th className="th">Status</th>
                  <th className="th">Health</th>
                  <th className="th">Operating h</th>
                  {canEdit && <th className="th text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((e) => (
                  <tr key={e.id}>
                    <td className="td font-mono text-xs">{e.assetTag}</td>
                    <td className="td font-medium">{e.name}</td>
                    <td className="td">{e.category || '—'}</td>
                    <td className="td">{facilityName(relId(e.facility))}</td>
                    <td className="td"><Badge tone={statusTone(e.status)}>{e.status}</Badge></td>
                    <td className="td">
                      <Badge tone={(e.healthScore ?? 100) >= 85 ? 'green' : (e.healthScore ?? 100) >= 60 ? 'amber' : 'red'}>
                        {fmtNum(e.healthScore, 0)}%
                      </Badge>
                    </td>
                    <td className="td">{fmtNum(e.operatingHours, 0)}</td>
                    {canEdit && (
                      <td className="td text-right">
                        <button className="rounded p-1.5 text-slate-500 hover:bg-slate-100" onClick={() => openEdit(e)}>
                          <Pencil className="h-4 w-4" />
                        </button>
                      </td>
                    )}
                  </tr>
                ))}
                {data?.length === 0 && (
                  <tr>
                    <td className="td text-slate-500" colSpan={8}>
                      No equipment.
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
        title={editing ? 'Edit equipment' : 'New equipment'}
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>Cancel</button>
            <button className="btn-primary" disabled={busy} onClick={save}>{busy ? 'Saving…' : 'Save'}</button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div className="grid grid-cols-2 gap-3">
          <F label="Asset tag" value={form.assetTag} onChange={(v) => setForm({ ...form, assetTag: v })} />
          <F label="Name" value={form.name} onChange={(v) => setForm({ ...form, name: v })} />
          <F label="Category" value={form.category} onChange={(v) => setForm({ ...form, category: v })} />
          <div>
            <label className="label">Facility</label>
            <select className="input" value={form.facilityId} onChange={(e) => setForm({ ...form, facilityId: e.target.value })}>
              <option value="">None</option>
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
              {statuses.map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </div>
          <F label="Health score" type="number" value={form.healthScore} onChange={(v) => setForm({ ...form, healthScore: v })} />
          <F label="Manufacturer" value={form.manufacturer} onChange={(v) => setForm({ ...form, manufacturer: v })} />
          <F label="Model" value={form.model} onChange={(v) => setForm({ ...form, model: v })} />
          <F label="Serial number" value={form.serialNumber} onChange={(v) => setForm({ ...form, serialNumber: v })} />
          <F label="Operating hours" type="number" value={form.operatingHours} onChange={(v) => setForm({ ...form, operatingHours: v })} />
        </div>
      </Modal>
    </div>
  );
}

function F({ label, value, onChange, type = 'text' }: { label: string; value: string; onChange: (v: string) => void; type?: string }) {
  return (
    <div>
      <label className="label">{label}</label>
      <input className="input" type={type} value={value} onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}
