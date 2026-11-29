import React, { useState, useEffect } from 'react';
import { History, Search, Filter } from 'lucide-react';
import { apiClient } from '../../services/api';
import { Transaction } from '../../types';
import { formatINR, formatDate } from '../../utils/formatters';

export const TransactionHistoryPage: React.FC = () => {
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState<string>('ALL');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchHistory = async () => {
      setLoading(true);
      try {
        const res = await apiClient.get<Transaction[]>('/api/transactions/history?limit=100');
        setTransactions(res.data);
      } catch (err) {
        console.error('Failed to load transaction history', err);
      } finally {
        setLoading(false);
      }
    };
    fetchHistory();
  }, []);

  const filteredTransactions = transactions.filter((t) => {
    const matchesSearch =
      t.transactionId.toString().includes(search) ||
      (t.description && t.description.toLowerCase().includes(search.toLowerCase()));

    const matchesType = typeFilter === 'ALL' || t.type === typeFilter;
    const matchesStatus = statusFilter === 'ALL' || t.status === statusFilter;

    return matchesSearch && matchesType && matchesStatus;
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
          <History className="h-6 w-6 text-accent-blue" />
          <span>Transaction Ledger</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Complete immutable audit history of all deposits, withdrawals, and transfers
        </p>
      </div>

      {/* Filter and Search Bar */}
      <div className="p-4 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card flex flex-col md:flex-row gap-4 justify-between items-center">
        <div className="relative w-full md:w-80">
          <Search className="h-4 w-4 text-slate-500 absolute left-3 top-3 pointer-events-none" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search reference or description..."
            className="w-full pl-9 pr-3 py-2 bg-navy-800 border border-navy-700 rounded-xl text-white text-xs focus:outline-none focus:border-accent-blue"
          />
        </div>

        <div className="flex items-center gap-3 w-full md:w-auto">
          <div className="flex items-center gap-2 text-xs text-slate-400">
            <Filter className="h-3.5 w-3.5" />
            <span>Type:</span>
          </div>
          <select
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value)}
            className="bg-navy-800 border border-navy-700 text-xs rounded-xl px-3 py-2 text-white focus:outline-none focus:border-accent-blue"
          >
            <option value="ALL">All Types</option>
            <option value="DEPOSIT">Deposit</option>
            <option value="WITHDRAWAL">Withdrawal</option>
            <option value="TRANSFER">Transfer</option>
          </select>

          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="bg-navy-800 border border-navy-700 text-xs rounded-xl px-3 py-2 text-white focus:outline-none focus:border-accent-blue"
          >
            <option value="ALL">All Statuses</option>
            <option value="SUCCESS">Success</option>
            <option value="QUARANTINED">Quarantined</option>
            <option value="FAILED">Failed</option>
          </select>
        </div>
      </div>

      {/* Table */}
      <div className="rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-slate-400">Loading ledger records...</div>
        ) : filteredTransactions.length === 0 ? (
          <div className="p-12 text-center text-slate-400">No transactions match your criteria.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-400 bg-navy-850/80 border-b border-navy-800">
                <tr>
                  <th className="py-3.5 px-6 font-semibold">Reference</th>
                  <th className="py-3.5 px-6 font-semibold">Date & Time</th>
                  <th className="py-3.5 px-6 font-semibold">Type</th>
                  <th className="py-3.5 px-6 font-semibold">Description</th>
                  <th className="py-3.5 px-6 font-semibold">Status</th>
                  <th className="py-3.5 px-6 font-semibold text-right">Amount</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-navy-800/60">
                {filteredTransactions.map((txn) => {
                  const isDeposit = txn.type === 'DEPOSIT';
                  const isQuarantined = txn.status === 'QUARANTINED';
                  return (
                    <tr key={txn.transactionId} className="hover:bg-navy-800/30 transition-colors">
                      <td className="py-3.5 px-6 font-mono text-xs font-semibold text-slate-300">
                        TXN-{txn.transactionId}
                      </td>
                      <td className="py-3.5 px-6 text-xs text-slate-400">
                        {formatDate(txn.createdAt)}
                      </td>
                      <td className="py-3.5 px-6 font-medium text-slate-200">
                        {txn.type}
                      </td>
                      <td className="py-3.5 px-6 text-xs text-slate-300 max-w-xs truncate">
                        {txn.description || '—'}
                      </td>
                      <td className="py-3.5 px-6">
                        <span
                          className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold ${
                            txn.status === 'SUCCESS'
                              ? 'bg-status-green/15 text-status-green border border-status-green/30'
                              : isQuarantined
                              ? 'bg-status-amber/15 text-status-amber border border-status-amber/30'
                              : 'bg-status-red/15 text-status-red border border-status-red/30'
                          }`}
                        >
                          {txn.status}
                        </span>
                      </td>
                      <td className={`py-3.5 px-6 text-right font-semibold ${isDeposit ? 'text-status-green' : 'text-slate-100'}`}>
                        {isDeposit ? '+' : '-'}{formatINR(txn.amount)}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
