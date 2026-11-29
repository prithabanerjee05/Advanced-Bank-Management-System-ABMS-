import React, { useEffect, useState } from 'react';
import { UserCircle, Mail, Phone, MapPin, Calendar, FileText } from 'lucide-react';
import { apiClient } from '../../services/api';
import { UserProfile } from '../../types';
import { formatDate } from '../../utils/formatters';

export const ProfilePage: React.FC = () => {
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const res = await apiClient.get<UserProfile>('/api/customer/profile');
        setProfile(res.data);
      } catch (err) {
        console.error('Failed to load profile', err);
      } finally {
        setLoading(false);
      }
    };
    fetchProfile();
  }, []);

  if (loading) {
    return <div className="p-8 text-center text-slate-400">Loading user profile...</div>;
  }

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
          <UserCircle className="h-6 w-6 text-accent-blue" />
          <span>Account Profile & KYC</span>
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          Registered customer identity and verified banking credentials
        </p>
      </div>

      <div className="p-6 rounded-2xl bg-navy-900 border border-navy-700/60 shadow-card space-y-6">
        <div className="flex items-center justify-between pb-6 border-b border-navy-800">
          <div className="flex items-center gap-4">
            <div className="h-16 w-16 rounded-2xl bg-accent-blue/20 text-accent-blue flex items-center justify-center font-bold text-2xl border border-accent-blue/30 shadow-glow">
              {profile?.fullName?.charAt(0) || 'U'}
            </div>
            <div>
              <h2 className="text-lg font-bold text-white">{profile?.fullName}</h2>
              <p className="text-xs text-slate-400">@{profile?.username}</p>
              <div className="inline-flex items-center gap-1.5 mt-1 px-2 py-0.5 rounded-full text-xs font-semibold bg-status-green/10 text-status-green border border-status-green/20">
                Status: {profile?.status}
              </div>
            </div>
          </div>
          <div className="text-right">
            <span className="text-xs text-slate-400 block">Assigned Role</span>
            <span className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-navy-800 border border-navy-700 text-slate-200">
              {profile?.role}
            </span>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <div className="flex items-start gap-3">
            <Mail className="h-4 w-4 text-accent-blue mt-1 shrink-0" />
            <div>
              <span className="text-xs text-slate-400 block">Email Address</span>
              <span className="text-sm font-medium text-slate-200">{profile?.email}</span>
            </div>
          </div>

          <div className="flex items-start gap-3">
            <Phone className="h-4 w-4 text-accent-teal mt-1 shrink-0" />
            <div>
              <span className="text-xs text-slate-400 block">Phone Number</span>
              <span className="text-sm font-medium text-slate-200">{profile?.phone || 'Not provided'}</span>
            </div>
          </div>

          <div className="flex items-start gap-3">
            <FileText className="h-4 w-4 text-status-amber mt-1 shrink-0" />
            <div>
              <span className="text-xs text-slate-400 block">Government ID / KYC</span>
              <span className="text-sm font-medium text-slate-200">{profile?.governmentId || 'Not provided'}</span>
            </div>
          </div>

          <div className="flex items-start gap-3">
            <Calendar className="h-4 w-4 text-slate-400 mt-1 shrink-0" />
            <div>
              <span className="text-xs text-slate-400 block">Registration Date</span>
              <span className="text-sm font-medium text-slate-200">{formatDate(profile?.createdAt)}</span>
            </div>
          </div>
        </div>

        <div className="pt-4 border-t border-navy-800 flex items-start gap-3">
          <MapPin className="h-4 w-4 text-status-red mt-1 shrink-0" />
          <div>
            <span className="text-xs text-slate-400 block">Residential Address</span>
            <span className="text-sm font-medium text-slate-200">{profile?.address || 'Not provided'}</span>
          </div>
        </div>
      </div>
    </div>
  );
};
