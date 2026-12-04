import { Route, Routes } from 'react-router-dom';
import RequireRole from './auth/RequireRole';
import { SUPPORT_ROLES } from './auth/roles';
import CompanyBookings from './pages/company/CompanyBookings';
import Home from './pages/consumer/Home';
import MyTrips from './pages/consumer/MyTrips';
import TripDetail from './pages/consumer/TripDetail';
import NotFound from './pages/NotFound';
import Params from './pages/staff/Params';
import RefundQueue from './pages/staff/RefundQueue';
import SupportBooking from './pages/staff/SupportBooking';
import SupportSearch from './pages/staff/SupportSearch';

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route
        path="/trips"
        element={
          <RequireRole roles={['traveller']}>
            <MyTrips />
          </RequireRole>
        }
      />
      <Route
        path="/trips/:pnr"
        element={
          <RequireRole roles={['traveller', 'travel_admin']}>
            <TripDetail />
          </RequireRole>
        }
      />
      <Route
        path="/company"
        element={
          <RequireRole roles={['travel_admin']}>
            <CompanyBookings />
          </RequireRole>
        }
      />
      <Route
        path="/support"
        element={
          <RequireRole roles={SUPPORT_ROLES}>
            <SupportSearch />
          </RequireRole>
        }
      />
      <Route
        path="/support/bookings/:pnr"
        element={
          <RequireRole roles={SUPPORT_ROLES}>
            <SupportBooking />
          </RequireRole>
        }
      />
      <Route
        path="/refunds"
        element={
          <RequireRole roles={['finance_approver']}>
            <RefundQueue />
          </RequireRole>
        }
      />
      <Route
        path="/admin/params"
        element={
          <RequireRole roles={['support_supervisor']}>
            <Params />
          </RequireRole>
        }
      />
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
