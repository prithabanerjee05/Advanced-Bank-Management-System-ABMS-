import React, { useEffect, useState } from 'react';
import { 
  Users, 
  History, 
  ShieldAlert, 
  IndianRupee, 
  RefreshCw 
} from 'lucide-react';
import { apiClient } from '../../services/api';
import { AdminDashboardMetrics } from '../../types';
import { formatINR } from '../../utils/formatters';

export const AdminDashboardPage: React.FC = () => {
  const [metrics, setMetrics] = useState<AdminDashboardMetrics | null>(null);
  const [loading, setLoading] = useState(true);

  const fetchMetrics = async () => {
    setLoading(true);
    try {
      const res = await apiClient.get<AdminDashboardMetrics>('/api/admin/dashboard');
      setMetrics(res.data);
    } catch (err) {
      console.error('Failed to load admin metrics', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMetrics();
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 p-6 rounded-2xl bg-gradient-to-r from-navy-900 via-navy-850 to-navy-800 border border-navy-700/60 shadow-card">
        <div>
          <h1 className="text-2xl font-bold text-white tracking-tight">
            Enterprise Banking Command Center
          </h1>
          <p className="text-sm text-slate-400 mt-0.5">
            Real-time fraud surveillance, quarantine queue resolution, and ledger audit
          </p>
        </div>
        <button
          onClick={fetchMetrics}
          disabled={loading}
          className="inline-flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-semibold bg-navy-800 hover:bg-navy-700 text-slate-200 border border-navy-700 transition-colors"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Refresh Metrics</span>
        </button>
      </div>

      {/* Metric Cards Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        <div className="p-5 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card">
          <div className="flex items-center justify-between text-slate-400 mb-3">
            <span className="text-xs font-semibold uppercase tracking-wider">Total Customers</span>
            <Users className="h-5 w-5 text-accent-blue" />
          </div>
          <div className="text-3xl font-extrabold text-white">
            {metrics?.totalUsers ?? '—'}
          </div>
          <div className="text-xs text-status-green mt-1">
            {metrics?.activeUsers ?? 0} Active | {metrics?.suspendedUsers ?? 0} Suspended
          </div>
        </div>

        <div className="p-5 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card">
          <div className="flex items-center justify-between text-slate-400 mb-3">
            <span className="text-xs font-semibold uppercase tracking-wider">Total Deposits Held</span>
            <IndianRupee className="h-5 w-5 text-status-green" />
          </div>
          <div className="text-2xl font-extrabold text-white truncate">
            {formatINR(metrics?.totalDepositedFunds)}
          </div>
          <div className="text-xs text-slate-400 mt-1">
            Across {metrics?.totalAccounts ?? 0} accounts
          </div>
        </div>

        <div className="p-5 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card">
          <div className="flex items-center justify-between text-slate-400 mb-3">
            <span className="text-xs font-semibold uppercase tracking-wider">Pending Quarantine</span>
            <ShieldAlert className="h-5 w-5 text-status-amber" />
          </div>
          <div className="text-3xl font-extrabold text-status-amber">
            {metrics?.pendingQuarantineCount ?? 0}
          </div>
          <div className="text-xs text-slate-400 mt-1">
            Requires admin approval/rejection
          </div>
        </div>

        <div className="p-5 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card">
          <div className="flex items-center justify-between text-slate-400 mb-3">
            <span className="text-xs font-semibold uppercase tracking-wider">Total Transactions</span>
            <History className="h-5 w-5 text-accent-teal" />
          </div>
          <div className="text-3xl font-extrabold text-white">
            {metrics?.totalTransactions ?? '—'}
          </div>
          <div className="text-xs text-slate-400 mt-1">
            {metrics?.criticalAuditCount ?? 0} critical audit events
          </div>
        </div>
      </div>

      {/* Transaction Volumes Breakdown */}
      <div className="p-6 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card">
        <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-400 mb-4">
          Transaction Volume by Operation Type
        </h2>
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div className="p-4 rounded-xl bg-navy-800 border border-navy-700 flex items-center justify-between">
            <div>
              <span className="text-xs text-slate-400 block">Deposits</span>
              <span className="text-xl font-bold text-white">
                {metrics?.transactionsByType?.DEPOSIT ?? 0}
              </span>
            </div>
            <span className="px-2 py-1 rounded-md text-xs font-semibold bg-status-green/15 text-status-green">
              DEPOSIT
            </span>
          </div>

          <div className="p-4 rounded-xl bg-navy-800 border border-navy-700 flex items-center justify-between">
            <div>
              <span className="text-xs text-slate-400 block">Withdrawals</span>
              <span className="text-xl font-bold text-white">
                {metrics?.transactionsByType?.WITHDRAWAL ?? 0}
              </span>
            </div>
            <span className="px-2 py-1 rounded-md text-xs font-semibold bg-accent-teal/15 text-accent-teal">
              WITHDRAWAL
            </span>
          </div>

          <div className="p-4 rounded-xl bg-navy-800 border border-navy-700 flex items-center justify-between">
            <div>
              <span className="text-xs text-slate-400 block">Transfers</span>
              <span className="text-xl font-bold text-white">
                {metrics?.transactionsByType?.TRANSFER ?? 0}
              </span>
            </div>
            <span className="px-2 py-1 rounded-md text-xs font-semibold bg-accent-blue/15 text-accent-blue">
              TRANSFER
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};
