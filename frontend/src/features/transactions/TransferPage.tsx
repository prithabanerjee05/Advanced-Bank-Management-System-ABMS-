import React, { useState, useEffect } from 'react';
import { ArrowLeftRight, AlertCircle, CheckCircle2, ShieldAlert } from 'lucide-react';
import { apiClient } from '../../services/api';
import { AccountSummary, TransactionResponse } from '../../types';
import { formatINR } from '../../utils/formatters';

export const TransferPage: React.FC = () => {
  const [account, setAccount] = useState<AccountSummary | null>(null);
  const [targetAccountNumber, setTargetAccountNumber] = useState('');
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('');
  const [loading, setLoading] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [response, setResponse] = useState<TransactionResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  const fetchAccount = async () => {
    try {
      const res = await apiClient.get<AccountSummary>('/api/customer/account');
      setAccount(res.data);
    } catch (err) {
      console.error(err);
    }
  };

  useEffect(() => {
    fetchAccount();
  }, []);

  const handleTransfer = async () => {
    setError(null);
    setLoading(true);
    try {
      const res = await apiClient.post<TransactionResponse>('/api/transactions/transfer', {
        targetAccountNumber: targetAccountNumber.trim(),
        amount: parseFloat(amount),
        description: description || 'Peer-to-peer transfer',
      });
      setResponse(res.data);
      setConfirming(false);
      setAmount('');
      setTargetAccountNumber('');
      setDescription('');
      await fetchAccount();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Transfer failed.');
    } finally {
      setLoading(false);
    }
  };

  const parsedAmount = parseFloat(amount) || 0;
  const isOverdrawn = account ? parsedAmount > account.balance : false;

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
          <ArrowLeftRight className="h-6 w-6 text-accent-blue" />
          <span>Transfer Funds</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Instant inter-account transfer with real-time fraud interception
        </p>
      </div>

      <div className="p-4 rounded-xl bg-navy-900 border border-navy-700/60 flex items-center justify-between">
        <div>
          <span className="text-xs text-slate-400 block">Sender Account</span>
          <span className="font-mono text-sm font-semibold text-slate-200">
            {account?.accountNumber || 'Loading...'}
          </span>
        </div>
        <div className="text-right">
          <span className="text-xs text-slate-400 block">Available Balance</span>
          <span className="text-sm font-bold text-white">
            {formatINR(account?.balance)}
          </span>
        </div>
      </div>

      {response && response.quarantined ? (
        <div className="p-5 rounded-2xl bg-status-amber/15 border border-status-amber/40 text-slate-100 space-y-2">
          <div className="flex items-center gap-2 font-bold text-status-amber">
            <ShieldAlert className="h-5 w-5" />
            <span>Transfer Held in Quarantine Queue</span>
          </div>
          <p className="text-sm text-slate-300">
            {response.message}
          </p>
          <div className="text-xs text-slate-400 pt-2 border-t border-status-amber/20 flex items-center justify-between">
            <span>Reference: TXN-{response.transactionId}</span>
            <span>Anomaly Score: {response.anomalyScore?.toFixed(3)}</span>
          </div>
        </div>
      ) : response && response.success ? (
        <div className="p-4 rounded-xl bg-status-green/10 border border-status-green/30 flex items-center gap-3 text-status-green text-sm">
          <CheckCircle2 className="h-5 w-5 shrink-0" />
          <div>
            <div className="font-semibold">{response.message}</div>
            <div className="text-xs text-slate-300">
              Reference: TXN-{response.transactionId} | New Balance: {formatINR(response.newBalance)}
            </div>
          </div>
        </div>
      ) : null}

      {error && (
        <div className="p-4 rounded-xl bg-status-red/10 border border-status-red/30 flex items-center gap-3 text-status-red text-sm">
          <AlertCircle className="h-5 w-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <div className="p-6 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card space-y-5">
        <div>
          <label className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-2">
            Recipient Account Number *
          </label>
          <input
            type="text"
            required
            value={targetAccountNumber}
            onChange={(e) => setTargetAccountNumber(e.target.value)}
            placeholder="e.g. ACC-100002"
            className="w-full px-4 py-3 bg-navy-800 border border-navy-700 rounded-xl text-white font-mono text-sm focus:outline-none focus:border-accent-blue"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-2">
            Transfer Amount (INR ₹) *
          </label>
          <input
            type="number"
            min="1"
            step="0.01"
            required
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            placeholder="10000.00"
            className="w-full px-4 py-3 bg-navy-800 border border-navy-700 rounded-xl text-white text-base focus:outline-none focus:border-accent-blue"
          />
          {isOverdrawn && (
            <p className="text-xs text-status-red mt-1">
              Amount exceeds available balance ({formatINR(account?.balance)}).
            </p>
          )}
        </div>

        <div>
          <label className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-2">
            Transfer Memo (Optional)
          </label>
          <input
            type="text"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="e.g. Vendor payment, project reimbursement"
            className="w-full px-4 py-2.5 bg-navy-800 border border-navy-700 rounded-xl text-white text-sm focus:outline-none focus:border-accent-blue"
          />
        </div>

        {!confirming ? (
          <button
            type="button"
            disabled={!targetAccountNumber || !amount || parsedAmount <= 0 || isOverdrawn}
            onClick={() => setConfirming(true)}
            className="w-full py-3 px-4 rounded-xl shadow-glow text-sm font-semibold text-white bg-accent-blue hover:bg-accent-hover transition-colors disabled:opacity-50"
          >
            Review Transfer of {formatINR(parsedAmount)}
          </button>
        ) : (
          <div className="space-y-3 p-4 rounded-xl bg-navy-800 border border-navy-700">
            <p className="text-sm text-slate-200">
              Confirm transfer of <strong className="text-accent-blue">{formatINR(parsedAmount)}</strong> to recipient <span className="font-mono text-white">{targetAccountNumber}</span>?
            </p>
            <div className="flex gap-3">
              <button
                type="button"
                disabled={loading}
                onClick={handleTransfer}
                className="flex-1 py-2.5 rounded-lg text-sm font-semibold text-white bg-accent-blue hover:bg-accent-hover transition-colors"
              >
                {loading ? 'Evaluating & Executing...' : 'Confirm Transfer'}
              </button>
              <button
                type="button"
                onClick={() => setConfirming(false)}
                className="px-4 py-2.5 rounded-lg text-sm font-semibold text-slate-300 bg-navy-700 hover:bg-navy-600 transition-colors"
              >
                Cancel
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
