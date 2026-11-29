import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { ShieldCheck, Lock, User, AlertCircle, Eye, EyeOff, ArrowRight } from 'lucide-react';
import { apiClient } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { AuthResponse } from '../../types';
import { FintechBackground } from '../../components/FintechBackground';

export const LoginPage: React.FC = () => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);

    try {
      const response = await apiClient.post<AuthResponse>('/api/auth/login', {
        username: username.trim(),
        password,
      });

      await login(response.data);
      if (response.data.role === 'ADMIN') {
        navigate('/admin');
      } else {
        navigate('/dashboard');
      }
    } catch (err: any) {
      const msg = err.response?.data?.message || 'Invalid username or password.';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="relative min-h-screen bg-navy-950 flex flex-col justify-center items-center py-10 px-4 sm:px-6 lg:px-8 font-sans overflow-x-hidden">
      {/* Animated Fintech Background */}
      <FintechBackground />

      <div className="relative z-10 w-full max-w-md mx-auto">
        {/* ABMS Header & Branding */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center h-16 w-16 rounded-2xl bg-gradient-to-br from-accent-blue/20 to-accent-teal/20 border border-accent-blue/35 text-accent-blue shadow-glow backdrop-blur-md mb-4 transition-transform hover:scale-105 duration-300">
            <ShieldCheck className="h-9 w-9 text-accent-blue" />
          </div>
          <h1 className="text-3xl font-extrabold text-white tracking-tight">
            ABMS
          </h1>
          <p className="text-xs font-semibold text-accent-teal tracking-widest uppercase mt-0.5">
            Advanced Bank Management System
          </p>
          <p className="text-sm text-slate-400 mt-2">
            Enterprise Banking with Isolation Forest ML Surveillance
          </p>
        </div>

        {/* Centered Premium Glassmorphism Card */}
        <div className="relative bg-navy-900/75 backdrop-blur-xl py-8 px-6 sm:px-8 rounded-3xl border border-navy-700/70 shadow-card hover:border-accent-blue/40 transition-all duration-300">
          {/* Subtle top inner highlight */}
          <div className="absolute inset-x-8 top-0 h-px bg-gradient-to-r from-transparent via-accent-blue/40 to-transparent" />

          <div className="mb-6">
            <h2 className="text-xl font-bold text-white tracking-tight">
              Welcome Back
            </h2>
            <p className="text-xs text-slate-400 mt-1">
              Sign in with your Email or Account ID to access your banking portal
            </p>
          </div>

          {error && (
            <div className="mb-5 p-3.5 rounded-xl bg-status-red/10 border border-status-red/30 flex items-center gap-3 text-status-red text-xs animate-shake">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <form className="space-y-4" onSubmit={handleSubmit}>
            {/* Email / Account ID Field */}
            <div>
              <label 
                htmlFor="login-username"
                className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
              >
                Email / Account ID
              </label>
              <div className="relative group">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                  <User className="h-4 w-4" />
                </div>
                <input
                  id="login-username"
                  type="text"
                  required
                  autoComplete="username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="e.g. john_doe or user@email.com"
                  className="block w-full pl-10 pr-3.5 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
                />
              </div>
            </div>

            {/* Password Field with Show/Hide */}
            <div>
              <label 
                htmlFor="login-password"
                className="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5"
              >
                Password
              </label>
              <div className="relative group">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-500 group-focus-within:text-accent-blue transition-colors">
                  <Lock className="h-4 w-4" />
                </div>
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  required
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••••••"
                  className="block w-full pl-10 pr-10 py-2.5 bg-navy-800/80 border border-navy-700 rounded-xl text-white placeholder-slate-500 text-sm focus:outline-none focus:border-accent-blue focus:ring-1 focus:ring-accent-blue transition-all"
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

            {/* Remember Me & Forgot Password */}
            <div className="flex items-center justify-between text-xs pt-1">
              <label className="flex items-center gap-2 text-slate-400 cursor-pointer select-none hover:text-slate-300">
                <input
                  type="checkbox"
                  checked={rememberMe}
                  onChange={(e) => setRememberMe(e.target.checked)}
                  className="h-3.5 w-3.5 rounded bg-navy-800 border-navy-700 text-accent-blue focus:ring-accent-blue focus:ring-offset-navy-900"
                />
                <span>Remember Me</span>
              </label>

              <button
                type="button"
                onClick={() => alert('For security reasons, password resets require contacting your branch administrator.')}
                className="text-xs font-medium text-accent-blue hover:text-accent-hover hover:underline transition-colors focus:outline-none"
              >
                Forgot Password?
              </button>
            </div>

            {/* Prominent Electric-Blue Login Button */}
            <button
              type="submit"
              disabled={loading}
              className="w-full mt-2 flex items-center justify-center gap-2 py-3 px-4 rounded-xl shadow-glow text-sm font-semibold text-white bg-accent-blue hover:bg-accent-hover focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-accent-blue transition-all duration-200 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
            >
              {loading ? (
                <div className="flex items-center gap-2">
                  <div className="h-4 w-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                  <span>Verifying Credentials...</span>
                </div>
              ) : (
                <>
                  <span>Sign In</span>
                  <ArrowRight className="h-4 w-4" />
                </>
              )}
            </button>
          </form>

          {/* Register Link */}
          <div className="mt-6 pt-5 border-t border-navy-800/80 text-center">
            <span className="text-xs text-slate-400">New to ABMS? </span>
            <Link 
              to="/register" 
              className="text-xs font-semibold text-accent-teal hover:text-accent-tealHover hover:underline transition-colors"
            >
              Register as a New Customer →
            </Link>
          </div>
        </div>

        {/* Security Footer Notice */}
        <div className="mt-6 text-center text-[11px] text-slate-500 flex items-center justify-center gap-2">
          <ShieldCheck className="h-3.5 w-3.5 text-accent-teal/80" />
          <span>256-Bit Encrypted Session • Real-Time Fraud Interception</span>
        </div>
      </div>
    </div>
  );
};
