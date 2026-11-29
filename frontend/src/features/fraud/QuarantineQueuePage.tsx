import React, { useState, useEffect } from 'react';
import { ShieldAlert, CheckCircle2, XCircle, Eye, AlertCircle } from 'lucide-react';
import { apiClient } from '../../services/api';
import { QuarantineEntry } from '../../types';
import { formatINR, formatDate } from '../../utils/formatters';

export const QuarantineQueuePage: React.FC = () => {
  const [entries, setEntries] = useState<QuarantineEntry[]>([]);
  const [selectedEntry, setSelectedEntry] = useState<QuarantineEntry | null>(null);
  const [adminNotes, setAdminNotes] = useState('');
  const [actionLoading, setActionLoading] = useState(false);
  const [notification, setNotification] = useState<{ type: 'success' | 'error'; message: string } | null>(null);
  const [loading, setLoading] = useState(true);

  const fetchQuarantine = async () => {
    setLoading(true);
    try {
      const res = await apiClient.get<QuarantineEntry[]>('/api/admin/quarantine');
      setEntries(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchQuarantine();
  }, []);

  const handleResolve = async (action: 'approve' | 'reject') => {
    if (!selectedEntry) return;
    setActionLoading(true);
    setNotification(null);
    try {
      const res = await apiClient.post(`/api/admin/quarantine/${selectedEntry.quarantineId}/${action}`, {
        notes: adminNotes || `Administrator ${action} action`,
      });
      setNotification({
        type: 'success',
        message: res.data.message || `Transaction ${action}d successfully.`,
      });
      setSelectedEntry(null);
      setAdminNotes('');
      await fetchQuarantine();
    } catch (err: any) {
      setNotification({
        type: 'error',
        message: err.response?.data?.message || `Failed to ${action} transaction.`,
      });
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
          <ShieldAlert className="h-6 w-6 text-status-amber" />
          <span>Fraud Quarantine Queue</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Review transactions flagged by the Isolation Forest ML anomaly interceptor
        </p>
      </div>

      {notification && (
        <div
          className={`p-4 rounded-xl border flex items-center gap-3 text-sm ${
            notification.type === 'success'
              ? 'bg-status-green/10 border-status-green/30 text-status-green'
              : 'bg-status-red/10 border-status-red/30 text-status-red'
          }`}
        >
          {notification.type === 'success' ? (
            <CheckCircle2 className="h-5 w-5 shrink-0" />
          ) : (
            <AlertCircle className="h-5 w-5 shrink-0" />
          )}
          <span>{notification.message}</span>
        </div>
      )}

      {/* Main Table */}
      <div className="rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-slate-400">Loading quarantine queue...</div>
        ) : entries.length === 0 ? (
          <div className="p-12 text-center text-slate-400">
            No pending quarantined transactions. Anomaly pipeline clear.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-400 bg-navy-850/80 border-b border-navy-800">
                <tr>
                  <th className="py-3.5 px-6 font-semibold">Queue ID</th>
                  <th className="py-3.5 px-6 font-semibold">Date & Time</th>
                  <th className="py-3.5 px-6 font-semibold">Sender Acc</th>
                  <th className="py-3.5 px-6 font-semibold">Receiver Acc</th>
                  <th className="py-3.5 px-6 font-semibold">Amount</th>
                  <th className="py-3.5 px-6 font-semibold">Anomaly Score</th>
                  <th className="py-3.5 px-6 font-semibold text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-navy-800/60">
                {entries.map((entry) => (
                  <tr key={entry.quarantineId} className="hover:bg-navy-800/30 transition-colors">
                    <td className="py-3.5 px-6 font-mono text-xs font-semibold text-status-amber">
                      Q-{entry.quarantineId}
                    </td>
                    <td className="py-3.5 px-6 text-xs text-slate-400">
                      {formatDate(entry.createdAt)}
                    </td>
                    <td className="py-3.5 px-6 font-mono text-xs text-slate-200">
                      {entry.fromAccount?.accountNumber || `ID: ${entry.fromAccount}`}
                    </td>
                    <td className="py-3.5 px-6 font-mono text-xs text-slate-200">
                      {entry.toAccount?.accountNumber || `ID: ${entry.toAccount}`}
                    </td>
                    <td className="py-3.5 px-6 font-bold text-white">
                      {formatINR(entry.amount)}
                    </td>
                    <td className="py-3.5 px-6">
                      <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-bold bg-status-red/15 text-status-red border border-status-red/30">
                        {entry.anomalyScore.toFixed(3)}
                      </span>
                    </td>
                    <td className="py-3.5 px-6 text-right">
                      <button
                        onClick={() => setSelectedEntry(entry)}
                        className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-semibold bg-accent-blue/15 text-accent-blue hover:bg-accent-blue/25 border border-accent-blue/30 transition-colors"
                      >
                        <Eye className="h-3.5 w-3.5" />
                        <span>Inspect & Resolve</span>
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Inspection & Resolution Modal */}
      {selectedEntry && (
        <div className="fixed inset-0 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4 z-50">
          <div className="bg-navy-900 border border-navy-700 rounded-2xl max-w-xl w-full p-6 shadow-card space-y-5">
            <div className="flex items-center justify-between pb-4 border-b border-navy-800">
              <div className="flex items-center gap-2">
                <ShieldAlert className="h-5 w-5 text-status-amber" />
                <h3 className="text-lg font-bold text-white">
                  Resolve Quarantined Transfer #{selectedEntry.quarantineId}
                </h3>
              </div>
              <button
                onClick={() => setSelectedEntry(null)}
                className="text-slate-400 hover:text-white text-sm"
              >
                ✕
              </button>
            </div>

            <div className="grid grid-cols-2 gap-4 text-xs bg-navy-850 p-4 rounded-xl border border-navy-800">
              <div>
                <span className="text-slate-400 block">Transfer Amount</span>
                <span className="text-sm font-bold text-white">{formatINR(selectedEntry.amount)}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Anomaly Score</span>
                <span className="text-sm font-bold text-status-red">{selectedEntry.anomalyScore.toFixed(4)}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Sender Account</span>
                <span className="font-mono text-slate-200">{selectedEntry.fromAccount?.accountNumber}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Receiver Account</span>
                <span className="font-mono text-slate-200">{selectedEntry.toAccount?.accountNumber}</span>
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-1">
                Extracted ML Telemetry Vector
              </label>
              <pre className="p-3 bg-navy-950 rounded-xl border border-navy-800 text-[11px] font-mono text-accent-teal overflow-x-auto">
                {JSON.stringify(JSON.parse(selectedEntry.featureVector || '{}'), null, 2)}
              </pre>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-2">
                Administrator Audit Notes *
              </label>
              <textarea
                rows={2}
                value={adminNotes}
                onChange={(e) => setAdminNotes(e.target.value)}
                placeholder="Reason for approval or permanent rejection..."
                className="w-full px-3 py-2 bg-navy-800 border border-navy-700 rounded-xl text-white text-xs focus:outline-none focus:border-accent-blue"
              />
            </div>

            <div className="flex gap-3 pt-2">
              <button
                disabled={actionLoading}
                onClick={() => handleResolve('approve')}
                className="flex-1 inline-flex items-center justify-center gap-2 py-2.5 rounded-xl text-xs font-semibold text-white bg-status-green hover:bg-emerald-600 transition-colors disabled:opacity-50"
              >
                <CheckCircle2 className="h-4 w-4" />
                <span>Approve & Release Funds</span>
              </button>

              <button
                disabled={actionLoading}
                onClick={() => handleResolve('reject')}
                className="flex-1 inline-flex items-center justify-center gap-2 py-2.5 rounded-xl text-xs font-semibold text-white bg-status-red hover:bg-rose-600 transition-colors disabled:opacity-50"
              >
                <XCircle className="h-4 w-4" />
                <span>Reject & Block Transfer</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
