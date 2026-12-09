import { useState } from 'react';
import { Pencil, Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, post, put } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Bioreactor, ProductionLine } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, statusTone } from '../components/ui';
import { fmtNum, relId } from '../lib/format';

const empty = {
  code: '',
  name: '',
  productionLineId: '',
  status: 'OFFLINE',
  capacityLiters: '',
  model: '',
  manufacturer: '',
  serialNumber: '',
};

export default function BioreactorsPage() {
  const { hasRole } = useAuth();
  const lines = useApi<ProductionLine[]>('/production-lines');
  const [filter, setFilter] = useState('');
  const { data, loading, error, reload } = useApi<Bioreactor[]>('/bioreactors', filter ? { productionLineId: filter } : undefined);
  const [modal, setModal] = useState(false);
  const [editing, setEditing] = useState<Bioreactor | null>(null);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canCreate = hasRole('ADMIN', 'MANAGER');
  const canUpdate = hasRole('ADMIN', 'MANAGER', 'OPERATOR');

  const openCreate = () => {
    setEditing(null);
    setForm({ ...empty, productionLineId: lines.data?.[0]?.id?.toString() ?? '' });
    setErr(null);
    setModal(true);
  };
  const openEdit = (b: Bioreactor) => {
    setEditing(b);
    setForm({
      code: b.code,
      name: b.name,
      productionLineId: relId(b.productionLine)?.toString() ?? '',
      status: b.status,
      capacityLiters: b.capacityLiters?.toString() ?? '',
      model: b.model ?? '',
      manufacturer: b.manufacturer ?? '',
      serialNumber: b.serialNumber ?? '',
    });
    setErr(null);
    setModal(true);
  };

  const save = async () => {
    setBusy(true);
    setErr(null);
    const payload = {
      ...form,
      productionLineId: Number(form.productionLineId),
      capacityLiters: form.capacityLiters === '' ? null : Number(form.capacityLiters),
    };
    try {
      if (editing) await put<Bioreactor>(`/bioreactors/${editing.id}`, payload);
      else await post<Bioreactor>('/bioreactors', payload);
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const lineName = (id: number | null) => lines.data?.find((l) => l.id === id)?.name ?? (id ? `#${id}` : '—');

  return (
    <div>
      <PageHeader
        title="Bioreactors"
        subtitle="Vessels available for fermentation runs."
        actions={
          canCreate && (
            <button className="btn-primary" onClick={openCreate}>
              <Plus className="h-4 w-4" /> New bioreactor
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}
      <div className="mb-4">
        <select className="input w-64" value={filter} onChange={(e) => setFilter(e.target.value)}>
          <option value="">All production lines</option>
          {lines.data?.map((l) => (
            <option key={l.id} value={l.id}>
              {l.name}
            </option>
          ))}
        </select>
      </div>
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {loading ? (
          <Spinner />
        ) : data?.length === 0 ? (
          <p className="text-sm text-slate-500">No bioreactors.</p>
        ) : (
          data?.map((b) => (
            <Card key={b.id} className="p-4">
              <div className="flex items-start justify-between">
                <div>
                  <p className="font-semibold text-slate-900">{b.name}</p>
                  <p className="font-mono text-xs text-slate-500">{b.code}</p>
                </div>
                <Badge tone={statusTone(b.status)}>{b.status}</Badge>
              </div>
              <dl className="mt-3 grid grid-cols-2 gap-2 text-xs">
                <div>
                  <dt className="text-slate-500">Capacity</dt>
                  <dd className="font-semibold text-slate-800">{fmtNum(b.capacityLiters, 0)} L</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Line</dt>
                  <dd className="font-semibold text-slate-800">{lineName(relId(b.productionLine))}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Model</dt>
                  <dd className="text-slate-700">{b.model || '—'}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Run hours</dt>
                  <dd className="text-slate-700">{fmtNum(b.totalRunHours, 0)}</dd>
                </div>
              </dl>
              {canUpdate && (
                <button className="btn-secondary mt-3 w-full" onClick={() => openEdit(b)}>
                  <Pencil className="h-4 w-4" /> Edit
                </button>
              )}
            </Card>
          ))
        )}
      </div>

      <Modal
        open={modal}
        title={editing ? 'Edit bioreactor' : 'New bioreactor'}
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
          <F label="Code" value={form.code} onChange={(v) => setForm({ ...form, code: v })} />
          <F label="Name" value={form.name} onChange={(v) => setForm({ ...form, name: v })} />
          <div>
            <label className="label">Production line</label>
            <select className="input" value={form.productionLineId} onChange={(e) => setForm({ ...form, productionLineId: e.target.value })}>
              <option value="">Select…</option>
              {lines.data?.map((l) => (
                <option key={l.id} value={l.id}>
                  {l.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Status</label>
            <select className="input" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              {['RUNNING', 'IDLE', 'CLEANING', 'MAINTENANCE', 'FAULT', 'OFFLINE'].map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </div>
          <F label="Capacity (L)" type="number" value={form.capacityLiters} onChange={(v) => setForm({ ...form, capacityLiters: v })} />
          <F label="Model" value={form.model} onChange={(v) => setForm({ ...form, model: v })} />
          <F label="Manufacturer" value={form.manufacturer} onChange={(v) => setForm({ ...form, manufacturer: v })} />
          <F label="Serial number" value={form.serialNumber} onChange={(v) => setForm({ ...form, serialNumber: v })} />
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
