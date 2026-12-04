import { useParams } from 'react-router-dom';
import BookingView from '../../components/BookingView';

export default function SupportBooking() {
  const { pnr } = useParams();
  return <BookingView pnr={pnr ?? ''} back={{ to: '/support', label: 'Support search' }} showTraveller />;
}
