import React, { useState, useEffect } from 'react';
import { FileText, Filter } from 'lucide-react';
import { apiClient } from '../../services/api';
import { AuditLog } from '../../types';
import { formatDate } from '../../utils/formatters';

export const AuditLogsPage: React.FC = () => {
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [severityFilter, setSeverityFilter] = useState<string>('ALL');
  const [loading, setLoading] = useState(true);

  const fetchLogs = async () => {
    setLoading(true);
    try {
      const url =
        severityFilter === 'ALL'
          ? '/api/admin/audit-logs?limit=100'
          : `/api/admin/audit-logs?severity=${severityFilter}&limit=100`;
      const res = await apiClient.get<AuditLog[]>(url);
      setLogs(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchLogs();
  }, [severityFilter]);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
          <FileText className="h-6 w-6 text-accent-blue" />
          <span>Security Audit Log Trail</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Immutable event ledger tracking logins, transfers, and quarantine interventions
        </p>
      </div>

      {/* Filter Header */}
      <div className="p-4 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card flex items-center justify-between">
        <div className="flex items-center gap-3">
          <Filter className="h-4 w-4 text-slate-400" />
          <span className="text-xs text-slate-300 font-medium">Filter Severity:</span>
          <select
            value={severityFilter}
            onChange={(e) => setSeverityFilter(e.target.value)}
            className="bg-navy-800 border border-navy-700 text-xs rounded-xl px-3 py-2 text-white focus:outline-none focus:border-accent-blue"
          >
            <option value="ALL">All Severities</option>
            <option value="INFO">INFO</option>
            <option value="WARNING">WARNING</option>
            <option value="CRITICAL">CRITICAL</option>
          </select>
        </div>

        <span className="text-xs text-slate-400">Events Recorded: {logs.length}</span>
      </div>

      {/* Logs Table */}
      <div className="rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-slate-400">Loading audit trail records...</div>
        ) : logs.length === 0 ? (
          <div className="p-12 text-center text-slate-400">No audit events match this severity.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-400 bg-navy-850/80 border-b border-navy-800">
                <tr>
                  <th className="py-3.5 px-6 font-semibold">Timestamp</th>
                  <th className="py-3.5 px-6 font-semibold">Action</th>
                  <th className="py-3.5 px-6 font-semibold">Actor</th>
                  <th className="py-3.5 px-6 font-semibold">IP Address</th>
                  <th className="py-3.5 px-6 font-semibold">Severity</th>
                  <th className="py-3.5 px-6 font-semibold">Payload Details</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-navy-800/60">
                {logs.map((log) => (
                  <tr key={log.logId} className="hover:bg-navy-800/30 transition-colors">
                    <td className="py-3.5 px-6 text-xs text-slate-400 whitespace-nowrap">
                      {formatDate(log.createdAt)}
                    </td>
                    <td className="py-3.5 px-6 font-mono text-xs font-semibold text-slate-200">
                      {log.action}
                    </td>
                    <td className="py-3.5 px-6 text-xs text-slate-300">
                      {log.user ? `@${log.user.username}` : 'System / Unauth'}
                    </td>
                    <td className="py-3.5 px-6 text-xs font-mono text-slate-400">
                      {log.ipAddress || '—'}
                    </td>
                    <td className="py-3.5 px-6">
                      <span
                        className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold ${
                          log.severity === 'CRITICAL'
                            ? 'bg-status-red/15 text-status-red border border-status-red/30'
                            : log.severity === 'WARNING'
                            ? 'bg-status-amber/15 text-status-amber border border-status-amber/30'
                            : 'bg-accent-blue/15 text-accent-blue border border-accent-blue/30'
                        }`}
                      >
                        {log.severity}
                      </span>
                    </td>
                    <td className="py-3.5 px-6 text-xs font-mono text-slate-400 max-w-sm truncate">
                      {log.details || '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
