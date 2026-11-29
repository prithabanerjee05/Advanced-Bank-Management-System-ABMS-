import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { ShieldCheck, AlertCircle, ArrowRight, Eye, EyeOff, Lock, User, Mail, Phone, FileText, MapPin } from 'lucide-react';
import { apiClient } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { AuthResponse } from '../../types';
import { FintechBackground } from '../../components/FintechBackground';

export const RegisterPage: React.FC = () => {
  const [formData, setFormData] = useState({
    username: '',
    password: '',
    fullName: '',
    email: '',
    phone: '',
    governmentId: '',
    address: '',
  });
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);

    try {
      const response = await apiClient.post<AuthResponse>('/api/auth/register', formData);
      await login(response.data);
      navigate('/dashboard');
    } catch (err: any) {
      const msg = err.response?.data?.message || (err.response?.data?.errors
        ? JSON.stringify(err.response?.data?.errors)
        : 'Registration failed. Please check inputs.');
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="relative min-h-screen bg-navy-950 flex flex-col justify-center items-center py-10 px-4 sm:px-6 lg:px-8 font-sans overflow-x-hidden">
      {/* Animated Fintech Background */}
      <FintechBackground />

      <div className="relative z-10 w-full max-w-2xl mx-auto">
        {/* Header & Branding */}
        <div className="text-center mb-6">
          <div className="inline-flex items-center justify-center h-14 w-14 rounded-2xl bg-gradient-to-br from-accent-blue/20 to-accent-teal/20 border border-accent-blue/35 text-accent-blue shadow-glow backdrop-blur-md mb-3 transition-transform hover:scale-105 duration-300">
            <ShieldCheck className="h-8 w-8 text-accent-blue" />
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight">
            Customer Onboarding & KYC
          </h1>
          <p className="text-xs font-semibold text-accent-teal tracking-widest uppercase mt-0.5">
            Advanced Bank Management System
          </p>
          <p className="text-xs sm:text-sm text-slate-400 mt-1.5">
            Open your secure bank account with automatic INR checking provisioning
          </p>
        </div>

        {/* Centered Glassmorphism Card */}
        <div className="relative bg-navy-900/75 backdrop-blur-xl py-7 px-6 sm:px-8 rounded-3xl border border-navy-700/70 shadow-card hover:border-accent-blue/40 transition-all duration-300">
          {/* Subtle top inner highlight */}
          <div className="absolute inset-x-8 top-0 h-px bg-gradient-to-r from-transparent via-accent-teal/40 to-transparent" />

          {error && (
            <div className="mb-5 p-3.5 rounded-xl bg-status-red/10 border border-status-red/30 flex items-center gap-3 text-status-red text-xs">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <form className="space-y-4" onSubmit={handleSubmit}>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {/* Username */}
              <div>
                <label 
                  htmlFor="register-username"
                  className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
                >
                  Username *
                </label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                    <User className="h-4 w-4" />
                  </div>
                  <input
                    id="register-username"
                    type="text"
                    name="username"
                    required
                    autoComplete="username"
                    value={formData.username}
                    onChange={handleChange}
                    placeholder="john_doe"
                    className="w-full pl-10 pr-3.5 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                  />
                </div>
              </div>

              {/* Password */}
              <div>
                <label 
                  htmlFor="register-password"
                  className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
                >
                  Password *
                </label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                    <Lock className="h-4 w-4" />
                  </div>
                  <input
                    id="register-password"
                    type={showPassword ? 'text' : 'password'}
                    name="password"
                    required
                    autoComplete="new-password"
                    value={formData.password}
                    onChange={handleChange}
                    placeholder="Min 6 characters"
                    className="w-full pl-10 pr-10 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    className="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-500 hover:text-slate-300 transition-colors focus:outline-none"
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? (
                      <EyeOff className="h-4 w-4" />
                    ) : (
                      <Eye className="h-4 w-4" />
                    )}
                  </button>
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {/* Full Legal Name */}
              <div>
                <label 
                  htmlFor="register-fullName"
                  className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
                >
                  Full Legal Name *
                </label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                    <User className="h-4 w-4" />
                  </div>
                  <input
                    id="register-fullName"
                    type="text"
                    name="fullName"
                    required
                    autoComplete="name"
                    value={formData.fullName}
                    onChange={handleChange}
                    placeholder="John Doe"
                    className="w-full pl-10 pr-3.5 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                  />
                </div>
              </div>

              {/* Email Address */}
              <div>
                <label 
                  htmlFor="register-email"
                  className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
                >
                  Email Address *
                </label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                    <Mail className="h-4 w-4" />
                  </div>
                  <input
                    id="register-email"
                    type="email"
                    name="email"
                    required
                    autoComplete="email"
                    value={formData.email}
                    onChange={handleChange}
                    placeholder="john@example.com"
                    className="w-full pl-10 pr-3.5 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                  />
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {/* Phone */}
              <div>
                <label 
                  htmlFor="register-phone"
                  className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
                >
                  Phone Number
                </label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                    <Phone className="h-4 w-4" />
                  </div>
                  <input
                    id="register-phone"
                    type="tel"
                    name="phone"
                    autoComplete="tel"
                    value={formData.phone}
                    onChange={handleChange}
                    placeholder="+91 98765 43210"
                    className="w-full pl-10 pr-3.5 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                  />
                </div>
              </div>

              {/* Government ID / KYC */}
              <div>
                <label 
                  htmlFor="register-governmentId"
                  className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
                >
                  Government ID / KYC No.
                </label>
                <div className="relative group">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                    <FileText className="h-4 w-4" />
                  </div>
                  <input
                    id="register-governmentId"
                    type="text"
                    name="governmentId"
                    value={formData.governmentId}
                    onChange={handleChange}
                    placeholder="PAN / Aadhaar / Passport"
                    className="w-full pl-10 pr-3.5 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                  />
                </div>
              </div>
            </div>

            {/* Address */}
            <div>
              <label 
                htmlFor="register-address"
                className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
              >
                Residential Address
              </label>
              <div className="relative group">
                <div className="absolute top-3 left-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                  <MapPin className="h-4 w-4" />
                </div>
                <textarea
                  id="register-address"
                  name="address"
                  rows={2}
                  value={formData.address}
                  onChange={handleChange}
                  placeholder="Street, locality, city, state, pin code"
                  className="w-full pl-10 pr-3.5 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full mt-2 flex items-center justify-center gap-2 py-3 px-4 rounded-xl shadow-glow text-sm font-semibold text-white bg-accent-blue hover:bg-accent-hover focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-accent-blue transition-all duration-200 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
            >
              {loading ? (
                <div className="flex items-center gap-2">
                  <div className="h-4 w-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                  <span>Provisioning Account & KYC...</span>
                </div>
              ) : (
                <>
                  <span>Complete Registration</span>
                  <ArrowRight className="h-4 w-4" />
                </>
              )}
            </button>
          </form>

          <div className="mt-5 pt-4 border-t border-navy-800/80 text-center">
            <span className="text-xs text-slate-400">Already registered? </span>
            <Link 
              to="/login" 
              className="text-xs font-semibold text-accent-blue hover:text-accent-hover hover:underline transition-colors"
            >
              Sign In to Existing Account →
            </Link>
          </div>
        </div>

        {/* Security Footer Notice */}
        <div className="mt-5 text-center text-[11px] text-slate-500 flex items-center justify-center gap-2">
          <ShieldCheck className="h-3.5 w-3.5 text-accent-teal/80" />
          <span>Automated INR Account Allocation • Strict KYC Encryption</span>
        </div>
      </div>
    </div>
  );
};
