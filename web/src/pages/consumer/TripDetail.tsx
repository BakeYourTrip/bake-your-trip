import { useParams } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import BookingView from '../../components/BookingView';

export default function TripDetail() {
  const { pnr } = useParams();
  const { hasRole } = useAuth();
  // A company admin who is not also a traveller reaches this page from the company list.
  const company = hasRole('travel_admin') && !hasRole('traveller');
  return (
    <BookingView
      pnr={pnr ?? ''}
      back={company ? { to: '/company', label: 'Company bookings' } : { to: '/trips', label: 'My trips' }}
      showTraveller={company}
    />
  );
}
