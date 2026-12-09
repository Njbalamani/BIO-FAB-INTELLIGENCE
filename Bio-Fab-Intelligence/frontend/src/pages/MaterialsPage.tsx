import { useState } from 'react';
import { PackageMinus, Pencil, Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, post, put } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { PageResponse, ProductionBatch, RawMaterial } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner } from '../components/ui';
import { fmtNum } from '../lib/format';

const empty = {
  materialCode: '',
  name: '',
  category: '',
  unit: '',
  quantityOnHand: '',
  reorderLevel: '',
  lotNumber: '',
  supplier: '',
  storageConditions: '',
  unitCost: '',
};

export default function MaterialsPage() {
  const { hasRole } = useAuth();
  const [lowOnly, setLowOnly] = useState(false);
  const { data, loading, error, reload } = useApi<RawMaterial[]>(lowOnly ? '/materials/low-stock' : '/materials');
  const batches = useApi<PageResponse<ProductionBatch>>('/batches', { page: 0, size: 100 });
  const [modal, setModal] = useState(false);
  const [editing, setEditing] = useState<RawMaterial | null>(null);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [usage, setUsage] = useState<RawMaterial | null>(null);
  const [usageForm, setUsageForm] = useState({ quantity: '', productionBatchId: '', notes: '' });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canEdit = hasRole('ADMIN', 'MANAGER');

  const openCreate = () => {
    setEditing(null);
    setForm({ ...empty });
    setErr(null);
    setModal(true);
  };
  const openEdit = (m: RawMaterial) => {
    setEditing(m);
    setForm({
      materialCode: m.materialCode,
      name: m.name,
      category: m.category ?? '',
      unit: m.unit,
      quantityOnHand: m.quantityOnHand?.toString() ?? '',
      reorderLevel: m.reorderLevel?.toString() ?? '',
      lotNumber: m.lotNumber ?? '',
      supplier: m.supplier ?? '',
      storageConditions: m.storageConditions ?? '',
      unitCost: m.unitCost?.toString() ?? '',
    });
    setErr(null);
    setModal(true);
  };

  const save = async () => {
    setBusy(true);
    setErr(null);
    const num = (v: string) => (v === '' ? null : Number(v));
    const payload = {
      ...form,
      quantityOnHand: num(form.quantityOnHand),
      reorderLevel: num(form.reorderLevel),
      unitCost: num(form.unitCost),
    };
    try {
      if (editing) await put<RawMaterial>(`/materials/${editing.id}`, payload);
      else await post<RawMaterial>('/materials', payload);
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const recordUsage = async () => {
    if (!usage) return;
    setBusy(true);
    setErr(null);
    try {
      await post('/materials/usage', {
        rawMaterialId: usage.id,
        quantity: Number(usageForm.quantity),
        productionBatchId: usageForm.productionBatchId ? Number(usageForm.productionBatchId) : null,
        notes: usageForm.notes,
      });
      setUsage(null);
      setUsageForm({ quantity: '', productionBatchId: '', notes: '' });
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Raw Materials"
        subtitle="Inventory on hand, reorder levels and consumption."
        actions={
          <>
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={lowOnly} onChange={(e) => setLowOnly(e.target.checked)} />
              Low stock only
            </label>
            {canEdit && (
              <button className="btn-primary" onClick={openCreate}>
                <Plus className="h-4 w-4" /> New material
              </button>
            )}
          </>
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
                  <th className="th">Category</th>
                  <th className="th">On hand</th>
                  <th className="th">Reorder</th>
                  <th className="th">Supplier</th>
                  <th className="th">Status</th>
                  <th className="th text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((m) => {
                  const low = m.reorderLevel != null && m.quantityOnHand <= m.reorderLevel;
                  return (
                    <tr key={m.id} className={low ? 'bg-amber-50/50' : ''}>
                      <td className="td font-mono text-xs">{m.materialCode}</td>
                      <td className="td font-medium">{m.name}</td>
                      <td className="td">{m.category || '—'}</td>
                      <td className="td">{fmtNum(m.quantityOnHand, 2)} {m.unit}</td>
                      <td className="td">{fmtNum(m.reorderLevel, 2)}</td>
                      <td className="td text-xs">{m.supplier || '—'}</td>
                      <td className="td">
                        <Badge tone={low ? 'red' : 'green'}>{low ? 'LOW STOCK' : 'OK'}</Badge>
                      </td>
                      <td className="td">
                        <div className="flex justify-end gap-2">
                          {hasRole('ADMIN', 'MANAGER', 'OPERATOR') && (
                            <button
                              className="rounded p-1.5 text-slate-500 hover:bg-slate-100"
                              title="Record usage"
                              onClick={() => { setUsage(m); setErr(null); }}
                            >
                              <PackageMinus className="h-4 w-4" />
                            </button>
                          )}
                          {canEdit && (
                            <button className="rounded p-1.5 text-slate-500 hover:bg-slate-100" onClick={() => openEdit(m)}>
                              <Pencil className="h-4 w-4" />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
                {data?.length === 0 && (
                  <tr>
                    <td className="td text-slate-500" colSpan={8}>
                      No materials.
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
        title={editing ? 'Edit material' : 'New material'}
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>Cancel</button>
            <button className="btn-primary" disabled={busy} onClick={save}>
              {busy ? 'Saving…' : 'Save'}
            </button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div className="grid grid-cols-2 gap-3">
          <F label="Material code" value={form.materialCode} onChange={(v) => setForm({ ...form, materialCode: v })} />
          <F label="Name" value={form.name} onChange={(v) => setForm({ ...form, name: v })} />
          <F label="Category" value={form.category} onChange={(v) => setForm({ ...form, category: v })} />
          <F label="Unit" value={form.unit} onChange={(v) => setForm({ ...form, unit: v })} />
          <F label="Quantity on hand" type="number" value={form.quantityOnHand} onChange={(v) => setForm({ ...form, quantityOnHand: v })} />
          <F label="Reorder level" type="number" value={form.reorderLevel} onChange={(v) => setForm({ ...form, reorderLevel: v })} />
          <F label="Lot number" value={form.lotNumber} onChange={(v) => setForm({ ...form, lotNumber: v })} />
          <F label="Supplier" value={form.supplier} onChange={(v) => setForm({ ...form, supplier: v })} />
          <F label="Unit cost" type="number" value={form.unitCost} onChange={(v) => setForm({ ...form, unitCost: v })} />
          <F label="Storage conditions" value={form.storageConditions} onChange={(v) => setForm({ ...form, storageConditions: v })} />
        </div>
      </Modal>

      <Modal
        open={!!usage}
        title={`Record usage — ${usage?.name ?? ''}`}
        onClose={() => setUsage(null)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setUsage(null)}>Cancel</button>
            <button className="btn-primary" disabled={busy} onClick={recordUsage}>
              {busy ? 'Recording…' : 'Record usage'}
            </button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <p className="text-sm text-slate-500">
          On hand: {fmtNum(usage?.quantityOnHand, 2)} {usage?.unit}
        </p>
        <F label={`Quantity (${usage?.unit ?? ''})`} type="number" value={usageForm.quantity} onChange={(v) => setUsageForm({ ...usageForm, quantity: v })} />
        <div>
          <label className="label">Production batch (optional)</label>
          <select className="input" value={usageForm.productionBatchId} onChange={(e) => setUsageForm({ ...usageForm, productionBatchId: e.target.value })}>
            <option value="">None</option>
            {batches.data?.content.map((b) => (
              <option key={b.id} value={b.id}>
                {b.batchCode}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label className="label">Notes</label>
          <textarea className="input" rows={2} value={usageForm.notes} onChange={(e) => setUsageForm({ ...usageForm, notes: e.target.value })} />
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
