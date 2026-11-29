import React, { useState } from 'react';
import { NavLink, useNavigate, useLocation } from 'react-router-dom';
import {
  LayoutDashboard,
  CreditCard,
  ArrowLeftRight,
  ArrowDownLeft,
  ArrowUpRight,
  History,
  UserCircle,
  LogOut,
  ShieldCheck,
  ShieldAlert,
  Users,
  FileText,
  Search,
  Bell,
  Menu,
  X,
  ChevronRight,
  TrendingUp
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { FintechBackground } from '../components/FintechBackground';
import { IcyBackground } from '../components/IcyBackground';

interface DashboardLayoutProps {
  children: React.ReactNode;
}

export const DashboardLayout: React.FC<DashboardLayoutProps> = ({ children }) => {
  const { user, role, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  const isCustomer = role !== 'ADMIN';
  const [sidebarMouseY, setSidebarMouseY] = useState<number | null>(null);

  const handleSidebarMouseMove = (e: React.MouseEvent<HTMLElement>) => {
    const rect = e.currentTarget.getBoundingClientRect();
    setSidebarMouseY(e.clientY - rect.top);
  };

  const handleSidebarMouseLeave = () => {
    setSidebarMouseY(null);
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const getGreeting = () => {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good morning';
    if (hour < 17) return 'Good afternoon';
    return 'Good evening';
  };

  const customerLinks = [
    { to: '/dashboard', label: 'Overview', icon: LayoutDashboard },
    { to: '/market', label: 'Market Hub', icon: TrendingUp },
    { to: '/account', label: 'My Accounts', icon: CreditCard },
    { to: '/history', label: 'Transactions', icon: History },
    { to: '/deposit', label: 'Deposits', icon: ArrowDownLeft },
    { to: '/withdraw', label: 'Withdrawals', icon: ArrowUpRight },
    { to: '/transfer', label: 'Transfer Money', icon: ArrowLeftRight },
    { to: '/profile', label: 'Profile & Security', icon: UserCircle },
  ];

  const adminLinks = [
    { to: '/admin', label: 'Overview', icon: LayoutDashboard },
    { to: '/admin/users', label: 'User Management', icon: Users },
    { to: '/admin/transactions', label: 'Transactions Ledger', icon: History },
    { to: '/admin/fraud-monitoring', label: 'Fraud Monitoring', icon: ShieldAlert },
    { to: '/admin/quarantine', label: 'Quarantine Queue', icon: ShieldCheck },
    { to: '/admin/audit-logs', label: 'Audit Logs', icon: FileText },
  ];

  const navLinks = isCustomer ? customerLinks : adminLinks;

  // For Admin views, we keep dark navy theme.
  if (!isCustomer) {
    return (
      <div className="flex h-screen bg-navy-950 text-slate-100 overflow-hidden font-sans">
        <aside className="w-64 bg-navy-900 border-r border-navy-700/60 flex flex-col justify-between shrink-0">
          <div>
            <div className="h-16 flex items-center gap-3 px-6 border-b border-navy-700/60">
              <div className="h-9 w-9 rounded-xl bg-accent-blue/20 border border-accent-blue/40 text-accent-blue flex items-center justify-center">
                <ShieldCheck className="h-5 w-5" />
              </div>
              <div>
                <span className="font-extrabold text-base tracking-tight text-white block">ABMS</span>
                <span className="text-[10px] text-accent-teal font-semibold tracking-wider uppercase block -mt-1">
                  Admin Central
                </span>
              </div>
            </div>

            <div className="p-4 mx-3 my-3 rounded-xl bg-navy-800/60 border border-navy-700/40">
              <div className="text-xs text-slate-400 font-medium">Logged in as</div>
              <div className="font-semibold text-sm text-slate-100 truncate">{user?.fullName || user?.username}</div>
              <div className="inline-flex items-center gap-1.5 mt-1 px-2 py-0.5 rounded-full text-[10px] font-semibold bg-accent-blue/20 text-accent-blue border border-accent-blue/30">
                <span className="h-1.5 w-1.5 rounded-full bg-accent-blue animate-pulse"></span>
                {role}
              </div>
            </div>

            <nav className="px-3 space-y-1">
              {navLinks.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.to === '/admin'}
                    className={({ isActive }) =>
                      `flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-colors ${isActive
                        ? 'bg-accent-blue text-white shadow-glow'
                        : 'text-slate-400 hover:text-slate-100 hover:bg-navy-800/80'
                      }`
                    }
                  >
                    <Icon className="h-4 w-4" />
                    <span>{item.label}</span>
                  </NavLink>
                );
              })}
            </nav>
          </div>

          <div className="p-3 border-t border-navy-700/60">
            <button
              onClick={handleLogout}
              className="flex items-center gap-3 w-full px-3 py-2.5 rounded-lg text-sm font-medium text-status-red hover:bg-status-red/10 transition-colors"
            >
              <LogOut className="h-4 w-4" />
              <span>Sign Out</span>
            </button>
          </div>
        </aside>

        <main className="flex-1 overflow-y-auto bg-navy-950 p-8 relative">
          <FintechBackground />
          <div className="max-w-7xl mx-auto space-y-6 relative z-10">
            {children}
          </div>
        </main>
      </div>
    );
  }

  // --- ICY BLUE FINTECH THEME WITH LIQUID GLASS SIDEBAR FOR CUSTOMER ---
  return (
    <div className="relative min-h-screen text-slate-800 flex flex-col md:flex-row font-sans selection:bg-accent-blue/20 selection:text-accent-blue overflow-x-hidden">
      {/* Continuously Animated Icy-Blue Background */}
      <IcyBackground />

      {/* Mobile Top App Bar */}
      <div className="md:hidden flex items-center justify-between px-4 py-3 bg-white/70 backdrop-blur-xl border-b border-white/60 sticky top-0 z-40 shadow-sm">
        <div className="flex items-center gap-2.5">
          <div className="h-9 w-9 rounded-xl bg-gradient-to-tr from-accent-blue to-accent-cyan flex items-center justify-center text-white shadow-md shadow-sky-500/20">
            <ShieldCheck className="h-5 w-5" />
          </div>
          <div>
            <span className="font-extrabold text-base tracking-tight text-slate-900 leading-none">ABMS</span>
            <span className="text-[10px] text-accent-cyan font-bold block uppercase tracking-wider">Online Banking</span>
          </div>
        </div>
        <button
          onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
          className="p-2 rounded-xl bg-white/80 text-slate-700 hover:bg-sky-50 transition-colors border border-sky-100 shadow-sm"
          aria-label="Toggle navigation"
        >
          {mobileMenuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {/* Mobile Navigation Drawer */}
      {mobileMenuOpen && (
        <div className="md:hidden fixed inset-0 z-50 bg-slate-900/30 backdrop-blur-sm flex">
          <div className="w-72 liquid-glass-panel h-full p-5 flex flex-col justify-between shadow-2xl animate-in slide-in-from-left duration-300 relative overflow-hidden">
            {/* Travelling sheen highlight */}
            <div className="absolute inset-0 pointer-events-none overflow-hidden">
              <div className="w-full h-32 bg-gradient-to-b from-transparent via-white/50 to-transparent -translate-y-full animate-glass-sheen" />
            </div>

            <div className="relative z-10">
              <div className="flex items-center justify-between pb-4 border-b border-sky-200/50 mb-4">
                <div className="flex items-center gap-2.5">
                  <div className="h-9 w-9 rounded-xl bg-gradient-to-tr from-accent-blue to-accent-cyan flex items-center justify-center text-white shadow-md">
                    <ShieldCheck className="h-5 w-5" />
                  </div>
                  <div>
                    <span className="font-bold text-base text-slate-900">ABMS Bank</span>
                    <span className="text-[10px] text-accent-cyan font-bold block uppercase">Customer Portal</span>
                  </div>
                </div>
                <button
                  onClick={() => setMobileMenuOpen(false)}
                  className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-white/60"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>

              {/* User mini badge */}
              <div className="p-3 mb-4 rounded-2xl bg-white/60 border border-white/80 backdrop-blur-md flex items-center gap-3 shadow-sm">
                <div className="h-9 w-9 rounded-full bg-gradient-to-tr from-accent-blue to-accent-teal text-white flex items-center justify-center font-bold text-xs shadow-inner">
                  {user?.fullName?.charAt(0) || user?.username?.charAt(0) || 'U'}
                </div>
                <div className="overflow-hidden">
                  <div className="text-xs font-bold text-slate-800 truncate">{user?.fullName || user?.username}</div>
                  <div className="text-[10px] text-sky-600 font-semibold">Active Customer</div>
                </div>
              </div>

              <nav className="space-y-1.5">
                {navLinks.map((item) => {
                  const Icon = item.icon;
                  const isActive = location.pathname === item.to;
                  return (
                    <NavLink
                      key={item.to}
                      to={item.to}
                      onClick={() => setMobileMenuOpen(false)}
                      className={`flex items-center gap-3 px-3.5 py-2.5 rounded-2xl text-sm font-semibold transition-all duration-200 ${isActive
                        ? 'bg-gradient-to-r from-accent-blue/90 to-sky-600 text-white shadow-md shadow-sky-500/25 border border-white/40'
                        : 'text-slate-700 hover:text-slate-900 hover:bg-white/60'
                        }`}
                    >
                      <Icon className="h-4 w-4" />
                      <span>{item.label}</span>
                    </NavLink>
                  );
                })}
              </nav>
            </div>

            <div className="relative z-10 pt-4 border-t border-sky-200/50">
              <button
                onClick={handleLogout}
                className="flex items-center gap-3 w-full px-3.5 py-2.5 rounded-2xl text-sm font-semibold text-rose-600 hover:bg-rose-50/80 transition-colors"
              >
                <LogOut className="h-4 w-4" />
                <span>Sign Out</span>
              </button>
            </div>
          </div>
          <div className="flex-1" onClick={() => setMobileMenuOpen(false)} />
        </div>
      )}

      {/* =========================================================================
          PREMIUM LIQUID GLASS SIDEBAR (Desktop & Tablet)
          With travelling sheen, liquid-glass highlights, and cursor follow spotlight
          ========================================================================= */}
      <aside
        onMouseMove={handleSidebarMouseMove}
        onMouseLeave={handleSidebarMouseLeave}
        className="hidden md:flex w-64 lg:w-72 flex-col justify-between p-4 lg:p-5 liquid-glass-panel shrink-0 sticky top-0 h-screen z-30 shadow-[0_8px_32px_0_rgba(186,230,253,0.37)] relative overflow-hidden group"
      >
        {/* Soft Travelling Light Reflection across glass surface */}
        <div className="absolute inset-0 pointer-events-none overflow-hidden select-none z-0">
          <div className="w-[180%] h-44 bg-gradient-to-b from-transparent via-white/45 to-transparent -translate-x-12 -translate-y-full animate-glass-sheen blur-[1px]" />

          {/* Dynamic Cursor Light Spot Following Pointer on Glass Surface */}
          {sidebarMouseY !== null && (
            <div
              className="absolute left-0 right-0 h-48 -translate-y-1/2 pointer-events-none transition-opacity duration-300 blur-2xl opacity-60"
              style={{
                top: `${sidebarMouseY}px`,
                background: 'radial-gradient(ellipse at center, rgba(56, 189, 248, 0.35) 0%, rgba(255, 255, 255, 0.45) 30%, transparent 70%)',
              }}
            />
          )}

          {/* Subtle cyan and electric-blue corner liquid glow */}
          <div className="absolute -top-16 -right-16 w-36 h-36 rounded-full bg-cyan-400/20 blur-2xl pointer-events-none" />
          <div className="absolute bottom-20 -left-16 w-40 h-40 rounded-full bg-sky-400/20 blur-2xl pointer-events-none" />
        </div>

        <div className="relative z-10 flex flex-col min-h-0 flex-1">
          {/* Brand Header */}
          <div className="flex items-center gap-3 px-2 py-1 mb-3 shrink-0">
            <div className="h-10 w-10 rounded-2xl bg-gradient-to-tr from-accent-blue via-sky-500 to-accent-teal flex items-center justify-center text-white shadow-lg shadow-sky-500/30 ring-2 ring-white/60 transition-transform duration-300 hover:scale-105">
              <ShieldCheck className="h-5 w-5" />
            </div>
            <div>
              <span className="font-extrabold text-base tracking-tight text-slate-900 block leading-tight">ABMS</span>
              <span className="text-[10px] font-bold text-accent-sky tracking-wider uppercase block">
                Banking Portal
              </span>
            </div>
          </div>

          {/* Customer Glass Badge */}
          <div className="p-2.5 mx-0.5 mb-3 rounded-2xl bg-white/60 backdrop-blur-md border border-white/80 shadow-sm transition-all duration-300 hover:bg-white/75 hover:shadow-md shrink-0">
            <div className="flex items-center gap-2.5">
              <div className="h-8 w-8 rounded-xl bg-gradient-to-tr from-accent-blue to-accent-teal text-white flex items-center justify-center font-bold text-xs shadow-md shadow-accent-blue/20 ring-1 ring-white/70">
                {user?.fullName?.charAt(0) || user?.username?.charAt(0) || 'U'}
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-[9px] text-slate-400 font-bold uppercase tracking-wider">Account Holder</div>
                <div className="font-bold text-xs text-slate-800 truncate">{user?.fullName || user?.username}</div>
              </div>
            </div>
          </div>

          {/* Navigation Links with Scrollable Flex Area */}
          <nav className="space-y-1 overflow-y-auto pr-1 flex-1">
            <div className="px-3 pb-1 text-[10px] font-bold uppercase tracking-wider text-slate-400 flex items-center justify-between sticky top-0 bg-transparent">
              <span>Main Menu</span>
              <span className="text-[9px] font-mono text-sky-600/70">PRO</span>
            </div>
            {navLinks.map((item) => {
              const Icon = item.icon;
              const isActive = location.pathname === item.to;
              return (
                <NavLink
                  key={item.label}
                  to={item.to}
                  end={item.to === '/dashboard'}
                  className={`relative flex items-center justify-between px-3.5 py-2 rounded-xl text-xs font-semibold transition-all duration-300 group ${isActive
                    ? 'bg-gradient-to-r from-accent-blue to-sky-600 text-white shadow-md shadow-sky-500/30 scale-[1.01] border border-white/40'
                    : 'text-slate-700 hover:text-slate-900 hover:bg-white/60 hover:shadow-xs hover:translate-x-1'
                    }`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div className={`p-1 rounded-lg transition-transform duration-300 group-hover:scale-110 ${isActive ? 'text-white' : 'text-sky-600 bg-sky-100/50 group-hover:bg-white'
                      }`}>
                      <Icon className="h-3.5 w-3.5" />
                    </div>
                    <span className="tracking-tight truncate">{item.label}</span>
                  </div>
                  {isActive ? (
                    <div className="h-1.5 w-1.5 rounded-full bg-white shadow-xs shrink-0" />
                  ) : (
                    <ChevronRight className="h-3 w-3 text-slate-400/70 opacity-0 group-hover:opacity-100 transition-opacity shrink-0" />
                  )}
                </NavLink>
              );
            })}
          </nav>
        </div>

        {/* Bottom Options & Sign Out */}
        <div className="relative z-10 pt-3 border-t border-white/60 shrink-0">
          <button
            onClick={handleLogout}
            className="flex items-center justify-center gap-2 w-full px-3 py-2 rounded-xl text-xs font-semibold text-rose-600 hover:bg-rose-50/80 border border-transparent hover:border-rose-200 transition-all cursor-pointer"
          >
            <LogOut className="h-3.5 w-3.5" />
            <span>Sign Out Session</span>
          </button>
        </div>
      </aside>

      {/* Main Content Pane with Top Navigation Bar */}
      <div className="flex-1 flex flex-col min-w-0 relative z-10 spatial-workspace">
        {/* Top Navigation Bar in Liquid Glass with Spatial Elevation */}
        <header className="sticky top-0 z-20 liquid-glass-panel border-b border-white/70 px-6 sm:px-8 py-3.5 flex items-center justify-between gap-4 shadow-sm translate-z-12">
          {/* Search field */}
          <div className="relative max-w-md w-full hidden sm:block">
            <Search className="h-4 w-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search transactions, reference IDs, operations..."
              className="w-full pl-9 pr-4 py-2 rounded-2xl bg-white/70 border border-white/90 text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-accent-blue/30 focus:border-accent-blue transition-all shadow-inner"
            />
          </div>

          {/* Right Header Controls */}
          <div className="flex items-center gap-3 ml-auto">
            {/* Notification Bell */}
            <button
              onClick={() => alert('All transactions and security monitors are currently normal.')}
              className="relative p-2.5 rounded-2xl bg-white/80 hover:bg-white border border-white/90 text-slate-600 transition-all shadow-sm hover:shadow-md cursor-pointer hover:scale-105 active:scale-95"
              aria-label="Notifications"
            >
              <Bell className="h-4 w-4" />
              <span className="absolute top-1.5 right-1.5 h-2 w-2 rounded-full bg-accent-blue" />
            </button>

            {/* User Greeting & Mini Card */}
            <div className="flex items-center gap-3 pl-2 border-l border-sky-200/50">
              <div className="text-right hidden sm:block">
                <div className="text-xs font-bold text-slate-800">
                  {getGreeting()}, {user?.fullName?.split(' ')[0] || user?.username}
                </div>
                <div className="text-[10px] font-medium text-slate-500">
                  Secure Customer Session
                </div>
              </div>
              <div className="h-9 w-9 rounded-xl bg-gradient-to-tr from-accent-blue to-accent-teal text-white flex items-center justify-center font-bold text-xs shadow-md shadow-accent-blue/20 ring-2 ring-white">
                {user?.fullName?.charAt(0) || user?.username?.charAt(0) || 'U'}
              </div>
            </div>
          </div>
        </header>

        {/* Main Dashboard Child Components with Spatial Stage Transition */}
        <main className="p-4 sm:p-6 lg:p-8 space-y-6 flex-1 spatial-page-enter">
          {children}
        </main>
      </div>
    </div>
  );
};
