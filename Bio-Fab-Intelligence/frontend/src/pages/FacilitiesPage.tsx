import { useState } from 'react';
import { Pencil, Plus, Trash2 } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { del, getErrorMessage, post, put } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Facility } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, statusTone } from '../components/ui';
import { fmtNum } from '../lib/format';

const empty = {
  code: '',
  name: '',
  location: '',
  country: '',
  status: 'ACTIVE',
  productionCapacityLiters: '',
  contactEmail: '',
  description: '',
};

export default function FacilitiesPage() {
  const { hasRole } = useAuth();
  const { data, loading, error, reload } = useApi<Facility[]>('/facilities');
  const [modal, setModal] = useState(false);
  const [editing, setEditing] = useState<Facility | null>(null);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);

  const canEdit = hasRole('ADMIN', 'MANAGER');
  const canDelete = hasRole('ADMIN');

  const openCreate = () => {
    setEditing(null);
    setForm({ ...empty });
    setErr(null);
    setModal(true);
  };
  const openEdit = (f: Facility) => {
    setEditing(f);
    setForm({
      code: f.code,
      name: f.name,
      location: f.location ?? '',
      country: f.country ?? '',
      status: f.status,
      productionCapacityLiters: f.productionCapacityLiters?.toString() ?? '',
      contactEmail: f.contactEmail ?? '',
      description: f.description ?? '',
    });
    setErr(null);
    setModal(true);
  };

  const save = async () => {
    setBusy(true);
    setErr(null);
    const payload = {
      ...form,
      productionCapacityLiters: form.productionCapacityLiters === '' ? null : Number(form.productionCapacityLiters),
    };
    try {
      if (editing) await put<Facility>(`/facilities/${editing.id}`, payload);
      else await post<Facility>('/facilities', payload);
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const remove = async (f: Facility) => {
    if (!confirm(`Delete facility ${f.name}?`)) return;
    try {
      await del(`/facilities/${f.id}`);
      await reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  return (
    <div>
      <PageHeader
        title="Facilities"
        subtitle="Manufacturing sites and their status."
        actions={
          canEdit && (
            <button className="btn-primary" onClick={openCreate}>
              <Plus className="h-4 w-4" /> New facility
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
                  <th className="th">Code</th>
                  <th className="th">Name</th>
                  <th className="th">Location</th>
                  <th className="th">Status</th>
                  <th className="th">Capacity (L)</th>
                  <th className="th">Contact</th>
                  {canEdit && <th className="th text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((f) => (
                  <tr key={f.id}>
                    <td className="td font-mono text-xs">{f.code}</td>
                    <td className="td font-medium">{f.name}</td>
                    <td className="td">
                      {[f.location, f.country].filter(Boolean).join(', ') || '—'}
                    </td>
                    <td className="td">
                      <Badge tone={statusTone(f.status)}>{f.status}</Badge>
                    </td>
                    <td className="td">{fmtNum(f.productionCapacityLiters, 0)}</td>
                    <td className="td text-xs text-slate-500">{f.contactEmail || '—'}</td>
                    {canEdit && (
                      <td className="td">
                        <div className="flex justify-end gap-2">
                          <button className="rounded p-1.5 text-slate-500 hover:bg-slate-100" onClick={() => openEdit(f)}>
                            <Pencil className="h-4 w-4" />
                          </button>
                          {canDelete && (
                            <button className="rounded p-1.5 text-rose-500 hover:bg-rose-50" onClick={() => remove(f)}>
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
                    <td className="td text-slate-500" colSpan={7}>
                      No facilities yet.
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
        title={editing ? 'Edit facility' : 'New facility'}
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
          <Text label="Code" value={form.code} onChange={(v) => setForm({ ...form, code: v })} />
          <Text label="Name" value={form.name} onChange={(v) => setForm({ ...form, name: v })} />
          <Text label="Location" value={form.location} onChange={(v) => setForm({ ...form, location: v })} />
          <Text label="Country" value={form.country} onChange={(v) => setForm({ ...form, country: v })} />
          <div>
            <label className="label">Status</label>
            <select className="input" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              {['ACTIVE', 'INACTIVE', 'MAINTENANCE', 'DECOMMISSIONED'].map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </div>
          <Text
            label="Capacity (L)"
            type="number"
            value={form.productionCapacityLiters}
            onChange={(v) => setForm({ ...form, productionCapacityLiters: v })}
          />
          <Text label="Contact email" value={form.contactEmail} onChange={(v) => setForm({ ...form, contactEmail: v })} />
        </div>
        <div>
          <label className="label">Description</label>
          <textarea
            className="input"
            rows={2}
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
        </div>
      </Modal>
    </div>
  );
}

export function Text({
  label,
  value,
  onChange,
  type = 'text',
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  type?: string;
}) {
  return (
    <div>
      <label className="label">{label}</label>
      <input className="input" type={type} value={value} onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}
