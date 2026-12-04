import { useEffect } from 'react';
import { useLocation } from 'react-router-dom';
import { ApiError } from './api/client';
import { useAuth } from './auth/AuthContext';
import ErrorState from './components/ErrorState';
import Layout from './components/Layout';
import { Loading } from './components/Skeleton';
import AppRoutes from './routes';
import ui from './styles/ui.module.css';

export default function App() {
  const { pathname } = useLocation();
  const { phase } = useAuth();

  // Move to the top when the page changes.
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);

  if (phase === 'starting') {
    return (
      <div className={ui.page}>
        <Loading label="Signing you in" />
      </div>
    );
  }

  return (
    <Layout>
      {phase === 'failed' && (
        <div className={ui.page}>
          <ErrorState error={new ApiError(0, 'Sign-in unavailable', 'Sign-in is not available right now. Try again in a few minutes.', null)} onRetry={() => window.location.reload()} />
        </div>
      )}
      <AppRoutes />
    </Layout>
  );
}
