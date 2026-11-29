import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { DashboardLayout } from './layouts/DashboardLayout';

// Auth pages
import { LoginPage } from './features/auth/LoginPage';
import { RegisterPage } from './features/auth/RegisterPage';

// Customer pages
import { CustomerDashboardPage } from './features/accounts/CustomerDashboardPage';
import { DepositPage } from './features/transactions/DepositPage';
import { WithdrawPage } from './features/transactions/WithdrawPage';
import { TransferPage } from './features/transactions/TransferPage';
import { TransactionHistoryPage } from './features/transactions/TransactionHistoryPage';
import { ProfilePage } from './features/accounts/ProfilePage';
import { MarketHubPage } from './features/market/MarketHubPage';

// Admin pages
import { AdminDashboardPage } from './features/admin/AdminDashboardPage';
import { QuarantineQueuePage } from './features/fraud/QuarantineQueuePage';
import { FraudMonitoringPage } from './features/fraud/FraudMonitoringPage';
import { UserManagementPage } from './features/admin/UserManagementPage';
import { AuditLogsPage } from './features/admin/AuditLogsPage';

const RootRedirect: React.FC = () => {
  const { isAuthenticated, role, isLoading } = useAuth();
  if (isLoading) return null;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  return <Navigate to={role === 'ADMIN' ? '/admin' : '/dashboard'} replace />;
};

export const App: React.FC = () => {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          {/* Public Auth Routes */}
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          {/* Customer Protected Routes */}
          <Route element={<ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']} />}>
            <Route
              path="/dashboard"
              element={
                <DashboardLayout>
                  <CustomerDashboardPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/market"
              element={
                <DashboardLayout>
                  <MarketHubPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/account"
              element={
                <DashboardLayout>
                  <CustomerDashboardPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/deposit"
              element={
                <DashboardLayout>
                  <DepositPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/withdraw"
              element={
                <DashboardLayout>
                  <WithdrawPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/transfer"
              element={
                <DashboardLayout>
                  <TransferPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/history"
              element={
                <DashboardLayout>
                  <TransactionHistoryPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/profile"
              element={
                <DashboardLayout>
                  <ProfilePage />
                </DashboardLayout>
              }
            />
          </Route>

          {/* Admin Protected Routes */}
          <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
            <Route
              path="/admin"
              element={
                <DashboardLayout>
                  <AdminDashboardPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/admin/users"
              element={
                <DashboardLayout>
                  <UserManagementPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/admin/transactions"
              element={
                <DashboardLayout>
                  <TransactionHistoryPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/admin/fraud-monitoring"
              element={
                <DashboardLayout>
                  <FraudMonitoringPage />
                </DashboardLayout>
              }
            />
            <Route
              path="/admin/quarantine"
              element={
                <DashboardLayout>
                  <QuarantineQueuePage />
                </DashboardLayout>
              }
            />
            <Route
              path="/admin/audit-logs"
              element={
                <DashboardLayout>
                  <AuditLogsPage />
                </DashboardLayout>
              }
            />
          </Route>

          {/* Fallback Root Route */}
          <Route path="/" element={<RootRedirect />} />
          <Route path="*" element={<RootRedirect />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
};
