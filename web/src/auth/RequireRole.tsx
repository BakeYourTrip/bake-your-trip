import { useEffect, type ReactNode } from 'react';
import Icon from '../art/Icon';
import EmptyState from '../components/EmptyState';
import { Loading } from '../components/Skeleton';
import ui from '../styles/ui.module.css';
import { useAuth } from './AuthContext';

export function NoAccess() {
  return (
    <div className={ui.page}>
      <EmptyState title="No access to this page">
        <p>Your account does not have a role for this page. If you think this is a mistake, ask your BYT contact to check the roles on your account.</p>
      </EmptyState>
    </div>
  );
}

/** Sends a signed-out visitor to the sign-in page, which brings them back to this address afterwards. */
function SignInRedirect() {
  const { login } = useAuth();
  useEffect(() => {
    login();
  }, [login]);
  return (
    <div className={ui.page}>
      <Loading label="Taking you to sign in" />
      <p className={ui.muted}>
        <Icon name="lock" size={14} /> Taking you to sign in…
      </p>
    </div>
  );
}

/** Renders its children only for users holding at least one of the roles. */
export default function RequireRole({ roles, children }: { roles: string[]; children: ReactNode }) {
  const { identity, hasRole } = useAuth();
  if (!identity) return <SignInRedirect />;
  if (!hasRole(...roles)) return <NoAccess />;
  return <>{children}</>;
}
