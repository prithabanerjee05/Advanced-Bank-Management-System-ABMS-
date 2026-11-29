import React, { useState, useEffect } from 'react';
import { ShieldAlert, Activity } from 'lucide-react';
import { apiClient } from '../../services/api';
import { QuarantineEntry, HealthResponse } from '../../types';
import { formatINR, formatDate } from '../../utils/formatters';

export const FraudMonitoringPage: React.FC = () => {
  const [entries, setEntries] = useState<QuarantineEntry[]>([]);
  const [health, setHealth] = useState<HealthResponse | null>(null);

  useEffect(() => {
    const fetchMonitoringData = async () => {
      try {
        const [qRes, hRes] = await Promise.all([
          apiClient.get<QuarantineEntry[]>('/api/admin/quarantine'),
          apiClient.get<HealthResponse>('/api/health'),
        ]);
        setEntries(qRes.data);
        setHealth(hRes.data);
      } catch (err) {
        console.error(err);
      }
    };
    fetchMonitoringData();
  }, []);

  const isMlOnline = health?.components?.mlService?.status === 'UP';

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
          <ShieldAlert className="h-6 w-6 text-accent-blue" />
          <span>Real-Time Fraud & Anomaly Monitoring</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Machine Learning Surveillance Core powered by Scikit-Learn Isolation Forest
        </p>
      </div>

      {/* Model & Service Status Banner */}
      <div className="p-5 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          <div
            className={`h-12 w-12 rounded-xl flex items-center justify-center border shadow-glow ${
              isMlOnline
                ? 'bg-status-green/15 text-status-green border-status-green/30'
                : 'bg-status-amber/15 text-status-amber border-status-amber/30'
            }`}
          >
            <Activity className="h-6 w-6" />
          </div>
          <div>
            <h2 className="text-base font-bold text-white">
              Isolation Forest Anomaly Service
            </h2>
            <p className="text-xs text-slate-400">
              Feature Vector: [amount_zscore, velocity_1h, std_dev_transfers, ip_locality_score]
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <span
            className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold ${
              isMlOnline
                ? 'bg-status-green/15 text-status-green border border-status-green/30'
                : 'bg-status-amber/15 text-status-amber border border-status-amber/30'
            }`}
          >
            <span
              className={`h-2 w-2 rounded-full ${
                isMlOnline ? 'bg-status-green animate-pulse' : 'bg-status-amber'
              }`}
            ></span>
            {isMlOnline ? 'ONLINE (Port 8000)' : 'FAIL-OPEN ACTIVE'}
          </span>
        </div>
      </div>

      {/* Feature Logic Explainability Panel */}
      <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
        <div className="p-4 rounded-xl bg-navy-900 border border-navy-700/60">
          <span className="text-[11px] font-semibold text-accent-blue uppercase tracking-wider block mb-1">
            Feature 1
          </span>
          <div className="text-sm font-bold text-white">amount_zscore</div>
          <p className="text-xs text-slate-400 mt-1">
            Deviation of transfer amount relative to account's historical mean in standard units (σ).
          </p>
        </div>

        <div className="p-4 rounded-xl bg-navy-900 border border-navy-700/60">
          <span className="text-[11px] font-semibold text-accent-teal uppercase tracking-wider block mb-1">
            Feature 2
          </span>
          <div className="text-sm font-bold text-white">velocity_1h</div>
          <p className="text-xs text-slate-400 mt-1">
            Count of outgoing transfers initiated by the sending account in the preceding 60 minutes.
          </p>
        </div>

        <div className="p-4 rounded-xl bg-navy-900 border border-navy-700/60">
          <span className="text-[11px] font-semibold text-status-amber uppercase tracking-wider block mb-1">
            Feature 3
          </span>
          <div className="text-sm font-bold text-white">std_dev_transfers</div>
          <p className="text-xs text-slate-400 mt-1">
            Historical population standard deviation of previous successful transfers.
          </p>
        </div>

        <div className="p-4 rounded-xl bg-navy-900 border border-navy-700/60">
          <span className="text-[11px] font-semibold text-status-red uppercase tracking-wider block mb-1">
            Feature 4
          </span>
          <div className="text-sm font-bold text-white">ip_locality_score</div>
          <p className="text-xs text-slate-400 mt-1">
            Deterministic locality differential: 0.05 (recognized subnet) vs 0.85 (foreign IP).
          </p>
        </div>
      </div>

      {/* Suspicious Incidents Overview */}
      <div className="p-6 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card">
        <h2 className="text-base font-bold text-white mb-4">
          Recently Quarantined Transfers ({entries.length})
        </h2>

        {entries.length === 0 ? (
          <div className="p-8 text-center text-slate-400 text-sm">
            No active anomalies detected. The system is operating normally within threshold boundaries (&lt; 0.70).
          </div>
        ) : (
          <div className="space-y-3">
            {entries.map((entry) => (
              <div
                key={entry.quarantineId}
                className="p-4 rounded-xl bg-navy-850 border border-navy-800 flex flex-col md:flex-row md:items-center justify-between gap-4"
              >
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-mono font-bold text-status-amber">
                      TXN #{entry.transaction?.transactionId || entry.quarantineId}
                    </span>
                    <span className="text-xs px-2 py-0.5 rounded-full bg-status-red/15 text-status-red font-semibold border border-status-red/30">
                      Score: {entry.anomalyScore.toFixed(3)}
                    </span>
                  </div>
                  <div className="text-xs text-slate-400 mt-1">
                    From {entry.fromAccount?.accountNumber} → {entry.toAccount?.accountNumber} | {formatDate(entry.createdAt)}
                  </div>
                </div>

                <div className="text-right">
                  <div className="text-base font-bold text-white">
                    {formatINR(entry.amount)}
                  </div>
                  <span className="text-xs text-status-amber font-semibold">
                    Held in Quarantine
                  </span>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
