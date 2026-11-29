import React, { useState, useEffect } from 'react';
import { ArrowUpRight, AlertCircle, CheckCircle2 } from 'lucide-react';
import { apiClient } from '../../services/api';
import { AccountSummary, TransactionResponse } from '../../types';
import { formatINR } from '../../utils/formatters';

export const WithdrawPage: React.FC = () => {
  const [account, setAccount] = useState<AccountSummary | null>(null);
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

  const handleWithdraw = async () => {
    setError(null);
    setLoading(true);
    try {
      const res = await apiClient.post<TransactionResponse>('/api/transactions/withdraw', {
        amount: parseFloat(amount),
        description: description || 'Self withdrawal',
      });
      setResponse(res.data);
      setConfirming(false);
      setAmount('');
      setDescription('');
      await fetchAccount();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Withdrawal operation failed.');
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
          <ArrowUpRight className="h-6 w-6 text-accent-teal" />
          <span>Withdraw Money</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Withdraw cash from your primary checking account
        </p>
      </div>

      <div className="p-4 rounded-xl bg-navy-900 border border-navy-700/60 flex items-center justify-between">
        <div>
          <span className="text-xs text-slate-400 block">Source Account</span>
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

      {response && (
        <div className="p-4 rounded-xl bg-status-green/10 border border-status-green/30 flex items-center gap-3 text-status-green text-sm">
          <CheckCircle2 className="h-5 w-5 shrink-0" />
          <div>
            <div className="font-semibold">{response.message}</div>
            <div className="text-xs text-slate-300">
              Reference: TXN-{response.transactionId} | Remaining Balance: {formatINR(response.newBalance)}
            </div>
          </div>
        </div>
      )}

      {error && (
        <div className="p-4 rounded-xl bg-status-red/10 border border-status-red/30 flex items-center gap-3 text-status-red text-sm">
          <AlertCircle className="h-5 w-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <div className="p-6 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card space-y-5">
        <div>
          <label className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-2">
            Withdrawal Amount (INR ₹) *
          </label>
          <input
            type="number"
            min="1"
            step="0.01"
            required
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            placeholder="2000.00"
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
            Description / Reason (Optional)
          </label>
          <input
            type="text"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="e.g. ATM withdrawal, travel cash"
            className="w-full px-4 py-2.5 bg-navy-800 border border-navy-700 rounded-xl text-white text-sm focus:outline-none focus:border-accent-blue"
          />
        </div>

        {!confirming ? (
          <button
            type="button"
            disabled={!amount || parsedAmount <= 0 || isOverdrawn}
            onClick={() => setConfirming(true)}
            className="w-full py-3 px-4 rounded-xl shadow-glow text-sm font-semibold text-white bg-accent-teal hover:bg-accent-tealHover transition-colors disabled:opacity-50"
          >
            Review Withdrawal of {formatINR(parsedAmount)}
          </button>
        ) : (
          <div className="space-y-3 p-4 rounded-xl bg-navy-800 border border-navy-700">
            <p className="text-sm text-slate-200">
              Confirm withdrawal of <strong className="text-accent-teal">{formatINR(parsedAmount)}</strong>?
            </p>
            <div className="flex gap-3">
              <button
                type="button"
                disabled={loading}
                onClick={handleWithdraw}
                className="flex-1 py-2.5 rounded-lg text-sm font-semibold text-white bg-accent-teal hover:bg-accent-tealHover transition-colors"
              >
                {loading ? 'Processing...' : 'Confirm Withdrawal'}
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
