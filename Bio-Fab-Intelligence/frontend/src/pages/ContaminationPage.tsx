import { useState } from 'react';
import { Plus, ShieldCheck } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, patch, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Bioreactor, ContaminationAlert, DeviationSeverity } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, statusTone } from '../components/ui';
import { fmtDate, fmtNum, relId } from '../lib/format';

const severities: DeviationSeverity[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

export default function ContaminationPage() {
  const { hasRole } = useAuth();
  const [unackOnly, setUnackOnly] = useState(false);
  const { data, loading, error, reload } = useApi<ContaminationAlert[]>(
    '/contamination',
    unackOnly ? { unacknowledged: true } : undefined
  );
  const bioreactors = useApi<Bioreactor[]>('/bioreactors');
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState({
    bioreactorId: '',
    severity: 'HIGH' as DeviationSeverity,
    detectionMethod: '',
    confidenceScore: '',
    description: '',
  });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canCreate = hasRole('ADMIN', 'MANAGER', 'OPERATOR', 'ANALYST');
  const canAck = hasRole('ADMIN', 'MANAGER', 'OPERATOR');

  const save = async () => {
    setBusy(true);
    setErr(null);
    try {
      await post('/contamination', {
        bioreactorId: form.bioreactorId ? Number(form.bioreactorId) : null,
        severity: form.severity,
        detectionMethod: form.detectionMethod,
        confidenceScore: form.confidenceScore === '' ? null : Number(form.confidenceScore),
        description: form.description,
      });
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const acknowledge = async (a: ContaminationAlert) => {
    try {
      await patch(`/contamination/${a.id}/acknowledge`);
      await reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const bioName = (id: number | null) => bioreactors.data?.find((b) => b.id === id)?.name ?? (id ? `#${id}` : '—');

  return (
    <div>
      <PageHeader
        title="Contamination Alerts"
        subtitle="Raise and acknowledge potential contamination events."
        actions={
          <>
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={unackOnly} onChange={(e) => setUnackOnly(e.target.checked)} />
              Unacknowledged only
            </label>
            {canCreate && (
              <button className="btn-primary" onClick={() => { setErr(null); setModal(true); }}>
                <Plus className="h-4 w-4" /> Raise alert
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
                  <th className="th">Detected</th>
                  <th className="th">Bioreactor</th>
                  <th className="th">Severity</th>
                  <th className="th">Method</th>
                  <th className="th">Confidence</th>
                  <th className="th">Description</th>
                  <th className="th">Status</th>
                  <th className="th text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((a) => (
                  <tr key={a.id} className={!a.acknowledged ? 'bg-rose-50/40' : ''}>
                    <td className="td text-xs">{fmtDate(a.detectedAt)}</td>
                    <td className="td">{bioName(relId(a.bioreactor))}</td>
                    <td className="td"><Badge tone={statusTone(a.severity)}>{a.severity}</Badge></td>
                    <td className="td text-xs">{a.detectionMethod || '—'}</td>
                    <td className="td">{fmtNum(a.confidenceScore, 2)}</td>
                    <td className="td max-w-xs truncate text-xs" title={a.description}>{a.description || '—'}</td>
                    <td className="td">
                      {a.acknowledged ? <Badge tone="green">ACKNOWLEDGED</Badge> : <Badge tone="red">OPEN</Badge>}
                    </td>
                    <td className="td text-right">
                      {canAck && !a.acknowledged && (
                        <button className="btn-secondary" onClick={() => acknowledge(a)}>
                          <ShieldCheck className="h-4 w-4" /> Acknowledge
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
                {data?.length === 0 && (
                  <tr>
                    <td className="td text-slate-500" colSpan={8}>
                      No contamination alerts.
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
        title="Raise contamination alert"
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>Cancel</button>
            <button className="btn-primary" disabled={busy} onClick={save}>{busy ? 'Saving…' : 'Raise alert'}</button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label">Bioreactor</label>
            <select className="input" value={form.bioreactorId} onChange={(e) => setForm({ ...form, bioreactorId: e.target.value })}>
              <option value="">None</option>
              {bioreactors.data?.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Severity</label>
            <select className="input" value={form.severity} onChange={(e) => setForm({ ...form, severity: e.target.value as DeviationSeverity })}>
              {severities.map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Detection method</label>
            <input className="input" value={form.detectionMethod} onChange={(e) => setForm({ ...form, detectionMethod: e.target.value })} />
          </div>
          <div>
            <label className="label">Confidence (0–1)</label>
            <input
              className="input"
              type="number"
              step="0.01"
              value={form.confidenceScore}
              onChange={(e) => setForm({ ...form, confidenceScore: e.target.value })}
            />
          </div>
        </div>
        <div>
          <label className="label">Description</label>
          <textarea className="input" rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </div>
      </Modal>
    </div>
  );
}
