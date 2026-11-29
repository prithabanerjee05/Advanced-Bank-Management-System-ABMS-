import React, { useState, useEffect } from 'react';
import { Users, UserCheck, UserX, Search } from 'lucide-react';
import { apiClient } from '../../services/api';
import { UserProfile, UserStatus } from '../../types';
import { formatDate } from '../../utils/formatters';

export const UserManagementPage: React.FC = () => {
  const [users, setUsers] = useState<UserProfile[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  const fetchUsers = async () => {
    setLoading(true);
    try {
      const res = await apiClient.get<UserProfile[]>('/api/admin/users');
      setUsers(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchUsers();
  }, []);

  const toggleStatus = async (user: UserProfile) => {
    const newStatus: UserStatus = user.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try {
      await apiClient.put(`/api/admin/users/${user.userId}/status?status=${newStatus}`);
      await fetchUsers();
    } catch (err) {
      console.error('Failed to update user status', err);
    }
  };

  const filteredUsers = users.filter(
    (u) =>
      u.username.toLowerCase().includes(search.toLowerCase()) ||
      u.fullName.toLowerCase().includes(search.toLowerCase()) ||
      u.email.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
          <Users className="h-6 w-6 text-accent-blue" />
          <span>Customer & User Directory</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Review customer onboarding, KYC compliance, and freeze/unfreeze accounts
        </p>
      </div>

      <div className="p-4 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card flex items-center justify-between">
        <div className="relative w-full md:w-80">
          <Search className="h-4 w-4 text-slate-500 absolute left-3 top-3 pointer-events-none" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by name, username, or email..."
            className="w-full pl-9 pr-3 py-2 bg-navy-800 border border-navy-700 rounded-xl text-white text-xs focus:outline-none focus:border-accent-blue"
          />
        </div>
        <span className="text-xs text-slate-400">Total Users: {users.length}</span>
      </div>

      <div className="rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-slate-400">Loading user directory...</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-400 bg-navy-850/80 border-b border-navy-800">
                <tr>
                  <th className="py-3.5 px-6 font-semibold">User</th>
                  <th className="py-3.5 px-6 font-semibold">Role</th>
                  <th className="py-3.5 px-6 font-semibold">KYC / Gov ID</th>
                  <th className="py-3.5 px-6 font-semibold">Registered</th>
                  <th className="py-3.5 px-6 font-semibold">Status</th>
                  <th className="py-3.5 px-6 font-semibold text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-navy-800/60">
                {filteredUsers.map((user) => (
                  <tr key={user.userId} className="hover:bg-navy-800/30 transition-colors">
                    <td className="py-3.5 px-6">
                      <div className="font-semibold text-white">{user.fullName}</div>
                      <div className="text-xs text-slate-400">@{user.username} • {user.email}</div>
                    </td>
                    <td className="py-3.5 px-6">
                      <span className="px-2 py-0.5 rounded text-xs font-semibold bg-navy-800 text-slate-300 border border-navy-700">
                        {user.role}
                      </span>
                    </td>
                    <td className="py-3.5 px-6 text-xs font-mono text-slate-300">
                      {user.governmentId || '—'}
                    </td>
                    <td className="py-3.5 px-6 text-xs text-slate-400">
                      {formatDate(user.createdAt)}
                    </td>
                    <td className="py-3.5 px-6">
                      <span
                        className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold ${
                          user.status === 'ACTIVE'
                            ? 'bg-status-green/15 text-status-green border border-status-green/30'
                            : 'bg-status-red/15 text-status-red border border-status-red/30'
                        }`}
                      >
                        {user.status}
                      </span>
                    </td>
                    <td className="py-3.5 px-6 text-right">
                      {user.role !== 'ADMIN' && (
                        <button
                          onClick={() => toggleStatus(user)}
                          className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors ${
                            user.status === 'ACTIVE'
                              ? 'bg-status-red/15 text-status-red hover:bg-status-red/25 border border-status-red/30'
                              : 'bg-status-green/15 text-status-green hover:bg-status-green/25 border border-status-green/30'
                          }`}
                        >
                          {user.status === 'ACTIVE' ? (
                            <>
                              <UserX className="h-3.5 w-3.5" />
                              <span>Suspend / Freeze</span>
                            </>
                          ) : (
                            <>
                              <UserCheck className="h-3.5 w-3.5" />
                              <span>Activate</span>
                            </>
                          )}
                        </button>
                      )}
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
