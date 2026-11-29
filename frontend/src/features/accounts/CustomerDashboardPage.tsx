import React, { useEffect, useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { 
  ArrowDownLeft, 
  ArrowUpRight, 
  ArrowLeftRight, 
  ShieldCheck, 
  ShieldAlert,
  RefreshCw,
  Clock,
  Wallet,
  TrendingUp,
  TrendingDown,
  Activity,
  CheckCircle2,
  AlertCircle,
  CreditCard,
  Lock,
  ExternalLink,
  PieChart as PieIcon,
  BarChart2
} from 'lucide-react';
import { apiClient } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { AccountSummary, Transaction } from '../../types';
import { formatINR, formatDate } from '../../utils/formatters';
import { TiltCard } from '../../components/TiltCard';

export const CustomerDashboardPage: React.FC = () => {
  const { user } = useAuth();
  const [account, setAccount] = useState<AccountSummary | null>(null);
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [accRes, txnRes] = await Promise.all([
        apiClient.get<AccountSummary>('/api/customer/account'),
        apiClient.get<Transaction[]>('/api/customer/transactions?limit=25'),
      ]);
      setAccount(accRes.data);
      setTransactions(txnRes.data);
    } catch (err: any) {
      console.error('Failed to load dashboard data', err);
      setError(err.response?.data?.message || 'Unable to retrieve customer banking data.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  // Compute Financial Analytics from real transaction data
  const metrics = useMemo(() => {
    let totalDeposits = 0;
    let totalWithdrawals = 0;
    let depositCount = 0;
    let withdrawalCount = 0;
    let transferCount = 0;
    let quarantinedCount = 0;

    // Monthly bucket calculations (last 6 months based on actual createdAt)
    const monthlyMap = new Map<string, { deposits: number; withdrawals: number }>();

    transactions.forEach((t) => {
      if (t.status === 'SUCCESS') {
        if (t.type === 'DEPOSIT') {
          totalDeposits += Number(t.amount);
          depositCount++;
        } else if (t.type === 'WITHDRAWAL') {
          totalWithdrawals += Number(t.amount);
          withdrawalCount++;
        } else if (t.type === 'TRANSFER') {
          // If transfer out or in
          totalWithdrawals += Number(t.amount);
          transferCount++;
        }
      }
      if (t.status === 'QUARANTINED') {
        quarantinedCount++;
      }

      // Group by month label e.g. "Nov", "Oct"
      try {
        const d = new Date(t.createdAt);
        const monthKey = d.toLocaleString('en-US', { month: 'short' });
        const current = monthlyMap.get(monthKey) || { deposits: 0, withdrawals: 0 };
        if (t.type === 'DEPOSIT') {
          current.deposits += Number(t.amount);
        } else {
          current.withdrawals += Number(t.amount);
        }
        monthlyMap.set(monthKey, current);
      } catch {
        // ignore date parse issues
      }
    });

    const totalCount = transactions.length;
    const monthlyList = Array.from(monthlyMap.entries()).map(([month, data]) => ({
      month,
      ...data,
    }));

    return {
      totalDeposits,
      totalWithdrawals,
      totalCount,
      depositCount,
      withdrawalCount,
      transferCount,
      quarantinedCount,
      monthlyList,
    };
  }, [transactions]);

  // Mask account number: e.g. "ACCT-8492019" -> "•••• •••• 2019"
  const maskedAccountNumber = useMemo(() => {
    if (!account?.accountNumber) return '•••• •••• ••••';
    const acc = account.accountNumber;
    const lastDigits = acc.slice(-4);
    return `•••• •••• ${lastDigits}`;
  }, [account]);

  // Flagged/Quarantined transactions list from actual backend data
  const securityAlerts = useMemo(() => {
    return transactions.filter(t => t.status === 'QUARANTINED' || (t.anomalyScore && t.anomalyScore > 0.6));
  }, [transactions]);

  return (
    <div className="space-y-6">
      {/* Top Welcome & Quick Refresh */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 p-6 rounded-3xl bg-white/80 backdrop-blur-xl border border-sky-200/70 shadow-icy-card">
        <div>
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-sky-100/70 text-sky-700 border border-sky-200/60 mb-2">
            <span className="h-2 w-2 rounded-full bg-accent-blue animate-pulse" />
            Live Customer Banking Portal
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
            Account Overview
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Real-time balance, transfer engine, and ML fraud surveillance for {user?.fullName || user?.username}
          </p>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={fetchData}
            disabled={loading}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-xs font-semibold bg-white hover:bg-sky-50 text-slate-700 border border-sky-200/80 shadow-sm transition-all hover:scale-105 duration-200 cursor-pointer disabled:opacity-50"
          >
            <RefreshCw className={`h-3.5 w-3.5 text-accent-blue ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh Data</span>
          </button>
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-2xl bg-rose-50 border border-rose-200 flex items-center gap-3 text-rose-700 text-sm">
          <AlertCircle className="h-5 w-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* 2. OVERALL LAYOUT - A. Account Overview (4 Summary Cards in Icy Theme with 3D Tilt & Cursor Glare) */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        {/* Card 1: Available Balance */}
        <TiltCard maxTilt={5} className="p-5 rounded-3xl bg-gradient-to-br from-white/90 to-sky-50/80 backdrop-blur-xl border border-sky-200/80 shadow-icy-card hover:shadow-icy-hover transition-all duration-300">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
              Total Balance
            </span>
            <div className="h-10 w-10 rounded-2xl bg-gradient-to-tr from-accent-blue to-sky-500 text-white flex items-center justify-center shadow-md shadow-sky-500/25">
              <Wallet className="h-5 w-5" />
            </div>
          </div>
          <div className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
            {loading ? (
              <div className="h-8 w-32 bg-sky-200/50 rounded-lg animate-pulse" />
            ) : (
              formatINR(account?.balance)
            )}
          </div>
          <div className="mt-3 pt-3 border-t border-sky-100 flex items-center justify-between text-xs">
            <span className="text-slate-500 font-medium">Currency</span>
            <span className="font-semibold text-accent-blue font-mono">
              {account?.currency || 'INR'} (₹)
            </span>
          </div>
        </TiltCard>

        {/* Card 2: Total Deposits */}
        <TiltCard maxTilt={5} className="p-5 rounded-3xl bg-gradient-to-br from-white/90 to-emerald-50/60 backdrop-blur-xl border border-emerald-100 shadow-icy-card hover:shadow-icy-hover transition-all duration-300">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
              Total Deposits
            </span>
            <div className="h-10 w-10 rounded-2xl bg-gradient-to-tr from-emerald-500 to-teal-400 text-white flex items-center justify-center shadow-md shadow-emerald-500/20">
              <TrendingUp className="h-5 w-5" />
            </div>
          </div>
          <div className="text-2xl sm:text-3xl font-extrabold text-emerald-700 tracking-tight">
            {loading ? (
              <div className="h-8 w-32 bg-emerald-100/50 rounded-lg animate-pulse" />
            ) : (
              formatINR(metrics.totalDeposits)
            )}
          </div>
          <div className="mt-3 pt-3 border-t border-emerald-100/60 flex items-center justify-between text-xs">
            <span className="text-slate-500 font-medium">Completed Inflow</span>
            <span className="font-semibold text-emerald-600">
              {metrics.depositCount} deposits
            </span>
          </div>
        </TiltCard>

        {/* Card 3: Total Withdrawals */}
        <TiltCard maxTilt={5} className="p-5 rounded-3xl bg-gradient-to-br from-white/90 to-amber-50/60 backdrop-blur-xl border border-amber-100 shadow-icy-card hover:shadow-icy-hover transition-all duration-300">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
              Total Withdrawals
            </span>
            <div className="h-10 w-10 rounded-2xl bg-gradient-to-tr from-amber-500 to-orange-400 text-white flex items-center justify-center shadow-md shadow-amber-500/20">
              <TrendingDown className="h-5 w-5" />
            </div>
          </div>
          <div className="text-2xl sm:text-3xl font-extrabold text-slate-800 tracking-tight">
            {loading ? (
              <div className="h-8 w-32 bg-amber-100/50 rounded-lg animate-pulse" />
            ) : (
              formatINR(metrics.totalWithdrawals)
            )}
          </div>
          <div className="mt-3 pt-3 border-t border-amber-100/60 flex items-center justify-between text-xs">
            <span className="text-slate-500 font-medium">Outflow Activity</span>
            <span className="font-semibold text-amber-600">
              {metrics.withdrawalCount + metrics.transferCount} txns
            </span>
          </div>
        </TiltCard>

        {/* Card 4: Total Transactions */}
        <TiltCard maxTilt={5} className="p-5 rounded-3xl bg-gradient-to-br from-white/90 to-sky-50/80 backdrop-blur-xl border border-sky-200/80 shadow-icy-card hover:shadow-icy-hover transition-all duration-300">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
              Total Transactions
            </span>
            <div className="h-10 w-10 rounded-2xl bg-gradient-to-tr from-sky-600 to-accent-cyan text-white flex items-center justify-center shadow-md shadow-sky-500/20">
              <Activity className="h-5 w-5" />
            </div>
          </div>
          <div className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
            {loading ? (
              <div className="h-8 w-24 bg-sky-200/50 rounded-lg animate-pulse" />
            ) : (
              metrics.totalCount
            )}
          </div>
          <div className="mt-3 pt-3 border-t border-sky-100 flex items-center justify-between text-xs">
            <span className="text-slate-500 font-medium">Security Status</span>
            <span className="inline-flex items-center gap-1 font-semibold text-emerald-600">
              <ShieldCheck className="h-3.5 w-3.5" />
              Surveillance OK
            </span>
          </div>
        </TiltCard>
      </div>

      {/* 2. OVERALL LAYOUT - D. Account Information + Quick Operations Panel */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* D. Account Information Glass Card */}
        <div className="lg:col-span-2 p-6 rounded-3xl spatial-card flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between mb-5">
              <div className="flex items-center gap-3">
                <div className="h-10 w-10 rounded-xl bg-sky-100 text-accent-blue flex items-center justify-center">
                  <CreditCard className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="text-base font-bold text-slate-900">Primary Bank Account</h2>
                  <p className="text-xs text-slate-500">ISO-20022 Enabled Checking Facility</p>
                </div>
              </div>
              <span className={`px-3 py-1 rounded-full text-xs font-bold ${
                account?.status === 'ACTIVE' 
                  ? 'bg-emerald-100 text-emerald-700 border border-emerald-200' 
                  : 'bg-amber-100 text-amber-700 border border-amber-200'
              }`}>
                {account?.status || 'ACTIVE'}
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 p-4 rounded-2xl bg-gradient-to-br from-sky-50/70 to-white border border-sky-100">
              <div>
                <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider block">
                  Masked Account No
                </span>
                <span className="text-sm font-mono font-bold text-slate-800 mt-0.5 block">
                  {maskedAccountNumber}
                </span>
              </div>
              <div>
                <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider block">
                  Account Type
                </span>
                <span className="text-sm font-semibold text-slate-800 mt-0.5 block">
                  Standard Savings / Checking
                </span>
              </div>
              <div>
                <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider block">
                  Account Holder
                </span>
                <span className="text-sm font-semibold text-slate-800 mt-0.5 block truncate">
                  {account?.ownerName || user?.fullName || 'Verified Customer'}
                </span>
              </div>
            </div>
          </div>

          <div className="mt-5 pt-4 border-t border-sky-100 flex flex-wrap items-center justify-between gap-3 text-xs text-slate-500">
            <div className="flex items-center gap-2">
              <Lock className="h-4 w-4 text-emerald-600" />
              <span>TLS 1.3 256-bit Secure Banking Session</span>
            </div>
            <Link
              to="/profile"
              className="font-semibold text-accent-blue hover:text-sky-700 flex items-center gap-1"
            >
              <span>Manage Profile & KYC Details</span>
              <ExternalLink className="h-3.5 w-3.5" />
            </Link>
          </div>
        </div>

        {/* Quick Operations Button Card */}
        <div className="p-6 rounded-3xl spatial-card flex flex-col justify-between">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-bold uppercase tracking-wider text-slate-500">
              Instant Actions
            </h2>
            <span className="text-[10px] font-bold text-accent-blue bg-sky-50 px-2 py-0.5 rounded-full border border-sky-200">
              24/7 Available
            </span>
          </div>

          <div className="space-y-3">
            <Link
              to="/transfer"
              className="flex items-center justify-between p-3.5 rounded-2xl bg-gradient-to-r from-sky-50 to-white hover:from-sky-100 hover:to-white border border-sky-200/80 transition-all shadow-sm group hover:-translate-y-0.5"
            >
              <div className="flex items-center gap-3">
                <div className="h-9 w-9 rounded-xl bg-accent-blue/15 text-accent-blue flex items-center justify-center group-hover:scale-110 transition-transform">
                  <ArrowLeftRight className="h-4 w-4" />
                </div>
                <div>
                  <span className="text-xs font-bold text-slate-800 block">Transfer Funds</span>
                  <span className="text-[10px] text-slate-500 block">IMPS / NEFT / RTGS</span>
                </div>
              </div>
              <span className="text-xs font-bold text-accent-blue group-hover:translate-x-1 transition-transform">→</span>
            </Link>

            <Link
              to="/deposit"
              className="flex items-center justify-between p-3.5 rounded-2xl bg-gradient-to-r from-emerald-50/60 to-white hover:from-emerald-100/70 hover:to-white border border-emerald-200/80 transition-all shadow-sm group hover:-translate-y-0.5"
            >
              <div className="flex items-center gap-3">
                <div className="h-9 w-9 rounded-xl bg-emerald-500/15 text-emerald-600 flex items-center justify-center group-hover:scale-110 transition-transform">
                  <ArrowDownLeft className="h-4 w-4" />
                </div>
                <div>
                  <span className="text-xs font-bold text-slate-800 block">Deposit Money</span>
                  <span className="text-[10px] text-slate-500 block">Instant credited to wallet</span>
                </div>
              </div>
              <span className="text-xs font-bold text-emerald-600 group-hover:translate-x-1 transition-transform">→</span>
            </Link>

            <Link
              to="/withdraw"
              className="flex items-center justify-between p-3.5 rounded-2xl bg-gradient-to-r from-amber-50/60 to-white hover:from-amber-100/70 hover:to-white border border-amber-200/80 transition-all shadow-sm group hover:-translate-y-0.5"
            >
              <div className="flex items-center gap-3">
                <div className="h-9 w-9 rounded-xl bg-amber-500/15 text-amber-600 flex items-center justify-center group-hover:scale-110 transition-transform">
                  <ArrowUpRight className="h-4 w-4" />
                </div>
                <div>
                  <span className="text-xs font-bold text-slate-800 block">Withdraw Cash</span>
                  <span className="text-[10px] text-slate-500 block">Self-withdrawal gateway</span>
                </div>
              </div>
              <span className="text-xs font-bold text-amber-600 group-hover:translate-x-1 transition-transform">→</span>
            </Link>
          </div>
        </div>
      </div>

      {/* 2. OVERALL LAYOUT - B. Financial Analytics (2 Chart Panels) */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Panel 1: Monthly Transaction Activity (Bar Chart) */}
        <div className="lg:col-span-2 p-6 rounded-3xl spatial-elevated-card">
          <div className="flex items-center justify-between mb-6">
            <div className="flex items-center gap-3">
              <div className="h-10 w-10 rounded-xl bg-sky-100 text-accent-blue flex items-center justify-center">
                <BarChart2 className="h-5 w-5" />
              </div>
              <div>
                <h2 className="text-base font-bold text-slate-900">Monthly Transaction Activity</h2>
                <p className="text-xs text-slate-500">Deposits vs Withdrawals from real ledger</p>
              </div>
            </div>
            <div className="flex items-center gap-4 text-xs font-semibold">
              <div className="flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-emerald-500" />
                <span className="text-slate-600">Deposits</span>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-accent-blue" />
                <span className="text-slate-600">Withdrawals</span>
              </div>
            </div>
          </div>

          {/* Real Bar Chart Visualization or Empty State */}
          {metrics.monthlyList.length === 0 ? (
            <div className="py-12 text-center text-slate-400 text-xs flex flex-col items-center justify-center">
              <Activity className="h-8 w-8 text-sky-300 mb-2" />
              <span>No historical monthly activity to graph yet.</span>
              <span className="text-[10px] text-slate-400 mt-1">Make your first deposit or transfer to populate charts.</span>
            </div>
          ) : (
            <div className="space-y-4 pt-2">
              {metrics.monthlyList.map((item) => {
                const maxVal = Math.max(item.deposits, item.withdrawals, 1000);
                const depPct = Math.min(100, Math.round((item.deposits / maxVal) * 100));
                const withPct = Math.min(100, Math.round((item.withdrawals / maxVal) * 100));

                return (
                  <div key={item.month} className="space-y-1.5">
                    <div className="flex items-center justify-between text-xs font-medium text-slate-700">
                      <span className="font-bold text-slate-900 w-12">{item.month}</span>
                      <div className="flex items-center gap-3 text-[11px] font-mono">
                        <span className="text-emerald-600 font-semibold">+{formatINR(item.deposits)}</span>
                        <span className="text-slate-400">/</span>
                        <span className="text-sky-600 font-semibold">-{formatINR(item.withdrawals)}</span>
                      </div>
                    </div>
                    {/* Double Bar */}
                    <div className="grid grid-cols-2 gap-2 h-4 bg-sky-50 rounded-full p-0.5 border border-sky-100 overflow-hidden">
                      <div className="h-full bg-emerald-500 rounded-full transition-all duration-500" style={{ width: `${depPct}%` }} />
                      <div className="h-full bg-accent-blue rounded-full transition-all duration-500" style={{ width: `${withPct}%` }} />
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Panel 2: Transaction Distribution Donut Chart */}
        <div className="p-6 rounded-3xl bg-white/80 backdrop-blur-xl border border-sky-200/70 shadow-icy-card flex flex-col justify-between">
          <div>
            <div className="flex items-center gap-3 mb-5">
              <div className="h-10 w-10 rounded-xl bg-teal-100 text-teal-700 flex items-center justify-center">
                <PieIcon className="h-5 w-5" />
              </div>
              <div>
                <h2 className="text-base font-bold text-slate-900">Transaction Distribution</h2>
                <p className="text-xs text-slate-500">Breakdown by operational type</p>
              </div>
            </div>

            {metrics.totalCount === 0 ? (
              <div className="py-12 text-center text-slate-400 text-xs">
                No transactions recorded yet.
              </div>
            ) : (
              <div className="space-y-4">
                {/* Visual Segment Progress Bar */}
                <div className="h-3 w-full rounded-full bg-sky-100 flex overflow-hidden p-0.5 border border-sky-200">
                  <div 
                    style={{ width: `${(metrics.depositCount / metrics.totalCount) * 100}%` }}
                    className="bg-emerald-500 h-full rounded-l-full" 
                    title="Deposits"
                  />
                  <div 
                    style={{ width: `${(metrics.withdrawalCount / metrics.totalCount) * 100}%` }}
                    className="bg-amber-500 h-full" 
                    title="Withdrawals"
                  />
                  <div 
                    style={{ width: `${(metrics.transferCount / metrics.totalCount) * 100}%` }}
                    className="bg-accent-blue h-full rounded-r-full" 
                    title="Transfers"
                  />
                </div>

                {/* Legend & Percentages */}
                <div className="space-y-2.5 pt-2">
                  <div className="flex items-center justify-between text-xs p-2 rounded-xl bg-emerald-50/70 border border-emerald-100">
                    <div className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full bg-emerald-500" />
                      <span className="font-semibold text-slate-700">Deposits</span>
                    </div>
                    <span className="font-bold text-emerald-700 font-mono">
                      {Math.round((metrics.depositCount / (metrics.totalCount || 1)) * 100)}% ({metrics.depositCount})
                    </span>
                  </div>

                  <div className="flex items-center justify-between text-xs p-2 rounded-xl bg-amber-50/70 border border-amber-100">
                    <div className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full bg-amber-500" />
                      <span className="font-semibold text-slate-700">Withdrawals</span>
                    </div>
                    <span className="font-bold text-amber-700 font-mono">
                      {Math.round((metrics.withdrawalCount / (metrics.totalCount || 1)) * 100)}% ({metrics.withdrawalCount})
                    </span>
                  </div>

                  <div className="flex items-center justify-between text-xs p-2 rounded-xl bg-sky-50/70 border border-sky-100">
                    <div className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full bg-accent-blue" />
                      <span className="font-semibold text-slate-700">Fund Transfers</span>
                    </div>
                    <span className="font-bold text-sky-700 font-mono">
                      {Math.round((metrics.transferCount / (metrics.totalCount || 1)) * 100)}% ({metrics.transferCount})
                    </span>
                  </div>
                </div>
              </div>
            )}
          </div>

          <div className="mt-4 pt-3 border-t border-sky-100 text-center">
            <span className="text-[11px] text-slate-400">
              Aggregated across all {metrics.totalCount} historical records
            </span>
          </div>
        </div>
      </div>

      {/* 2. OVERALL LAYOUT - C. Recent Transactions & E. Fraud & Security Panel */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* C. Recent Transactions Table */}
        <div className="lg:col-span-2 p-6 rounded-3xl spatial-elevated-card">
          <div className="flex items-center justify-between mb-5">
            <div className="flex items-center gap-3">
              <div className="h-10 w-10 rounded-xl bg-sky-100 text-accent-blue flex items-center justify-center">
                <Clock className="h-5 w-5" />
              </div>
              <div>
                <h2 className="text-base font-bold text-slate-900">Recent Transactions</h2>
                <p className="text-xs text-slate-500">Latest operations on your account</p>
              </div>
            </div>
            <Link 
              to="/history" 
              className="text-xs font-bold text-accent-blue hover:text-sky-700 flex items-center gap-1 bg-sky-50 px-3 py-1.5 rounded-xl border border-sky-200 transition-colors"
            >
              <span>View All</span>
              <span>→</span>
            </Link>
          </div>

          {loading ? (
            <div className="space-y-3 py-6">
              {[1, 2, 3].map((i) => (
                <div key={i} className="h-12 bg-sky-100/50 rounded-xl animate-pulse" />
              ))}
            </div>
          ) : transactions.length === 0 ? (
            <div className="text-center py-12 text-slate-400 text-xs">
              No transactions found on this account yet.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs sm:text-sm">
                <thead>
                  <tr className="border-b border-sky-100 text-[11px] uppercase tracking-wider text-slate-400">
                    <th className="pb-3 font-semibold">Ref ID</th>
                    <th className="pb-3 font-semibold">Type</th>
                    <th className="pb-3 font-semibold">Date & Time</th>
                    <th className="pb-3 font-semibold">Status</th>
                    <th className="pb-3 font-semibold text-right">Amount (₹)</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sky-100">
                  {transactions.slice(0, 6).map((txn) => {
                    const isDeposit = txn.type === 'DEPOSIT';
                    const isQuarantined = txn.status === 'QUARANTINED';
                    const isFailed = txn.status === 'FAILED';

                    return (
                      <tr key={txn.transactionId} className="hover:bg-sky-50/60 transition-colors">
                        <td className="py-3 font-mono text-xs font-bold text-slate-700">
                          TXN-{txn.transactionId}
                        </td>
                        <td className="py-3">
                          <span className="font-semibold text-slate-800">
                            {txn.type}
                          </span>
                        </td>
                        <td className="py-3 text-xs text-slate-500">
                          {formatDate(txn.createdAt)}
                        </td>
                        <td className="py-3">
                          <span
                            className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold ${
                              txn.status === 'SUCCESS'
                                ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                                : isQuarantined
                                ? 'bg-amber-50 text-amber-700 border border-amber-200'
                                : 'bg-rose-50 text-rose-700 border border-rose-200'
                            }`}
                          >
                            {txn.status === 'SUCCESS' && <CheckCircle2 className="h-3 w-3" />}
                            {isQuarantined && <ShieldAlert className="h-3 w-3" />}
                            {isFailed && <AlertCircle className="h-3 w-3" />}
                            <span>{txn.status}</span>
                          </span>
                        </td>
                        <td className={`py-3 text-right font-bold font-mono ${
                          isDeposit ? 'text-emerald-600' : 'text-slate-800'
                        }`}>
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

        {/* E. Fraud & Security Panel */}
        <div className="p-6 rounded-3xl bg-white/80 backdrop-blur-xl border border-sky-200/70 shadow-icy-card flex flex-col justify-between">
          <div>
            <div className="flex items-center gap-3 mb-5">
              <div className="h-10 w-10 rounded-xl bg-accent-blue/15 text-accent-blue flex items-center justify-center">
                <ShieldCheck className="h-5 w-5" />
              </div>
              <div>
                <h2 className="text-base font-bold text-slate-900">Fraud & Security Panel</h2>
                <p className="text-xs text-slate-500">ML Isolation Forest Surveillance</p>
              </div>
            </div>

            {/* Engine status indicator */}
            <div className="p-4 rounded-2xl bg-gradient-to-br from-sky-50 to-white border border-sky-200/80 mb-4 shadow-sm">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold text-slate-800">Scikit-Learn Microservice</span>
                <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-600 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200">
                  <span className="h-1.5 w-1.5 rounded-full bg-emerald-500 animate-pulse" />
                  ONLINE
                </span>
              </div>
              <p className="text-[11px] text-slate-500 mt-1">
                Every deposit, withdrawal, and fund transfer is evaluated in real time for anomaly deviations.
              </p>
            </div>

            {/* Alerts section */}
            <div className="space-y-3">
              <div className="text-xs font-bold uppercase tracking-wider text-slate-400">
                Security Alerts & Quarantine
              </div>

              {securityAlerts.length === 0 ? (
                <div className="p-4 rounded-2xl bg-emerald-50/60 border border-emerald-100 flex items-start gap-3">
                  <CheckCircle2 className="h-5 w-5 text-emerald-600 shrink-0 mt-0.5" />
                  <div>
                    <div className="text-xs font-bold text-emerald-800">All Clear — No Flagged Transactions</div>
                    <div className="text-[11px] text-emerald-600 mt-0.5">
                      Your account activity shows normal behavioral patterns with zero quarantined operations.
                    </div>
                  </div>
                </div>
              ) : (
                <div className="space-y-2">
                  {securityAlerts.map((alert) => (
                    <div key={alert.transactionId} className="p-3 rounded-xl bg-amber-50 border border-amber-200 flex items-start gap-2.5">
                      <ShieldAlert className="h-4 w-4 text-amber-600 shrink-0 mt-0.5" />
                      <div className="min-w-0 flex-1">
                        <div className="text-xs font-bold text-amber-900">
                          TXN-{alert.transactionId} Under Review
                        </div>
                        <div className="text-[11px] text-amber-700">
                          Amount: {formatINR(alert.amount)} • Anomaly Score: {alert.anomalyScore?.toFixed(2) || 'High'}
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="mt-5 pt-3 border-t border-sky-100">
            <Link
              to="/history"
              className="w-full py-2.5 px-4 rounded-xl text-xs font-bold text-center block bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 transition-colors"
            >
              Inspect Complete Security Audit Ledger →
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
};
