import { useEffect, useState } from 'react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { RefreshCw, Server } from 'lucide-react';
import { get, getErrorMessage } from '../lib/api';
import type { NodeMetric, SystemMetrics } from '../lib/types';
import { Badge, Card, ErrorBanner, PageHeader, Spinner, StatCard } from '../components/ui';
import { fmtDate, fmtNum, fmtPercent } from '../lib/format';

export default function InfrastructurePage() {
  const [system, setSystem] = useState<SystemMetrics | null>(null);
  const [nodes, setNodes] = useState<NodeMetric[]>([]);
  const [history, setHistory] = useState<NodeMetric[]>([]);
  const [selectedNode, setSelectedNode] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [auto, setAuto] = useState(true);

  const load = async () => {
    try {
      const [sys, nds] = await Promise.all([
        get<SystemMetrics>('/infrastructure/system'),
        get<NodeMetric[]>('/infrastructure/nodes'),
      ]);
      setSystem(sys);
      setNodes(nds);
      setError(null);
      if (!selectedNode && nds.length > 0) setSelectedNode(nds[0].nodeId);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
    if (!auto) return;
    const id = setInterval(load, 15000);
    return () => clearInterval(id);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [auto]);

  useEffect(() => {
    if (!selectedNode) {
      setHistory([]);
      return;
    }
    get<NodeMetric[]>(`/infrastructure/nodes/${encodeURIComponent(selectedNode)}/history`)
      .then((h) => setHistory([...h].reverse()))
      .catch(() => setHistory([]));
  }, [selectedNode]);

  return (
    <div>
      <PageHeader
        title="Linux Infrastructure Monitoring"
        subtitle="Live JVM/host metrics for the backend plus metrics posted by Linux edge agents."
        actions={
          <>
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={auto} onChange={(e) => setAuto(e.target.checked)} />
              Auto-refresh (15s)
            </label>
            <button className="btn-secondary" onClick={() => void load()}>
              <RefreshCw className="h-4 w-4" /> Refresh
            </button>
          </>
        }
      />
      {error && <ErrorBanner message={error} />}
      {loading ? (
        <Spinner />
      ) : (
        <>
          <div className="mb-2 flex items-center gap-2 text-sm font-semibold text-slate-700">
            <Server className="h-4 w-4" /> Backend node (real measurements)
          </div>
          <div className="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-6">
            <StatCard label="CPU load (system)" value={fmtPercent(system?.systemCpuLoad)} tone="blue" />
            <StatCard label="CPU load (process)" value={fmtPercent(system?.processCpuLoad)} tone="blue" />
            <StatCard
              label="Heap used"
              value={`${fmtNum(system?.heapUsedMb, 0)} / ${fmtNum(system?.heapMaxMb, 0)} MB`}
            />
            <StatCard
              label="Physical memory free"
              value={`${fmtNum(system?.physicalFreeMb, 0)} / ${fmtNum(system?.physicalTotalMb, 0)} MB`}
            />
            <StatCard
              label="Disk free"
              value={`${fmtNum(system?.diskFreeGb, 1)} / ${fmtNum(system?.diskTotalGb, 1)} GB`}
              tone={(system?.diskFreeGb ?? 99) < 5 ? 'red' : 'green'}
            />
            <StatCard label="JVM uptime" value={formatUptime(system?.jvmUptimeSeconds)} />
          </div>
          <p className="mt-2 text-xs text-slate-500">
            {system?.osName} {system?.osVersion} · {system?.availableProcessors} processors · sampled {fmtDate(system?.timestamp)}
          </p>

          <div className="mt-6 grid gap-4 xl:grid-cols-3">
            <Card className="overflow-hidden xl:col-span-1">
              <div className="border-b border-slate-200 px-4 py-3 text-sm font-semibold text-slate-700">
                Edge agent nodes ({nodes.length})
              </div>
              {nodes.length === 0 ? (
                <div className="p-5 text-sm text-slate-500">
                  No agent metrics yet. Install <code className="rounded bg-slate-100 px-1">linux/monitoring/system_monitor.py</code>{' '}
                  on a host and configure <code className="rounded bg-slate-100 px-1">MONITOR_AGENT_KEY</code>.
                </div>
              ) : (
                <ul className="divide-y divide-slate-100">
                  {nodes.map((n) => (
                    <li key={n.id}>
                      <button
                        className={`w-full px-4 py-3 text-left hover:bg-slate-50 ${
                          selectedNode === n.nodeId ? 'bg-brand-50' : ''
                        }`}
                        onClick={() => setSelectedNode(n.nodeId)}
                      >
                        <div className="flex items-center justify-between">
                          <span className="text-sm font-semibold text-slate-800">{n.nodeId}</span>
                          <Badge tone={(n.cpuPercent ?? 0) > 85 ? 'red' : (n.cpuPercent ?? 0) > 60 ? 'amber' : 'green'}>
                            {fmtPercent(n.cpuPercent)} CPU
                          </Badge>
                        </div>
                        <p className="mt-0.5 text-xs text-slate-500">
                          {n.hostname} · mem {fmtPercent(n.memoryPercent)} · disk {fmtPercent(n.diskPercent)}
                        </p>
                        <p className="text-[11px] text-slate-400">{fmtDate(n.recordedAt)}</p>
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </Card>

            <Card className="p-4 xl:col-span-2">
              <p className="mb-3 text-sm font-semibold text-slate-700">
                Node history {selectedNode ? `— ${selectedNode}` : ''}
              </p>
              {history.length === 0 ? (
                <p className="text-sm text-slate-500">Select a node with reported history.</p>
              ) : (
                <ResponsiveContainer width="100%" height={300}>
                  <AreaChart data={history.map((h) => ({ ...h, time: new Date(h.recordedAt).toLocaleTimeString() }))}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="time" tick={{ fontSize: 11 }} />
                    <YAxis tick={{ fontSize: 11 }} domain={[0, 100]} />
                    <Tooltip />
                    <Area type="monotone" dataKey="cpuPercent" stroke="#2f8169" fill="#d5ebe3" name="CPU %" />
                    <Area type="monotone" dataKey="memoryPercent" stroke="#7c3aed" fill="#ede9fe" name="Memory %" />
                    <Area type="monotone" dataKey="diskPercent" stroke="#d97706" fill="#fef3c7" name="Disk %" />
                  </AreaChart>
                </ResponsiveContainer>
              )}
            </Card>
          </div>
        </>
      )}
    </div>
  );
}

function formatUptime(seconds?: number): string {
  if (!seconds) return '—';
  const d = Math.floor(seconds / 86400);
  const h = Math.floor((seconds % 86400) / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  return `${d}d ${h}h ${m}m`;
}
