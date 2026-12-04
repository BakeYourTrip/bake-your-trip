import { useEffect, useRef, useState, type ReactNode } from 'react';
import { Link, NavLink, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { SUPPORT_ROLES, homePath, roleLabel } from '../auth/roles';
import { BrandLogo } from '../art/Brand';
import Icon, { type IconName } from '../art/Icon';
import { AIRLINES } from '../art/airlines';
import { cx } from '../lib/cx';
import { initials } from '../lib/people';
import AskBytWidget from './AskBytWidget';
import styles from './Layout.module.css';

interface NavItem {
  to: string;
  label: string;
  icon: IconName;
  roles: string[];
}

const NAV: NavItem[] = [
  { to: '/trips', label: 'My trips', icon: 'luggage', roles: ['traveller'] },
  { to: '/company', label: 'Company bookings', icon: 'briefcase', roles: ['travel_admin'] },
  { to: '/support', label: 'Support', icon: 'search', roles: SUPPORT_ROLES },
  { to: '/refunds', label: 'Refund queue', icon: 'refund', roles: ['finance_approver'] },
  { to: '/admin/params', label: 'Parameters', icon: 'sliders', roles: ['support_supervisor'] },
];

function AccountMenu() {
  const { identity, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const wrap = useRef<HTMLDivElement>(null);
  const { pathname } = useLocation();

  useEffect(() => setOpen(false), [pathname]);

  useEffect(() => {
    if (!open) return undefined;
    function onPointer(event: MouseEvent) {
      if (wrap.current && !wrap.current.contains(event.target as Node)) setOpen(false);
    }
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') setOpen(false);
    }
    document.addEventListener('mousedown', onPointer);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('mousedown', onPointer);
      document.removeEventListener('keydown', onKey);
    };
  }, [open]);

  if (!identity) return null;
  const name = identity.name || identity.username;
  const home = homePath(identity);

  return (
    <div className={styles.account} ref={wrap}>
      <button type="button" className={styles.avatarButton} aria-haspopup="menu" aria-expanded={open} onClick={() => setOpen((v) => !v)}>
        <span className={styles.avatar} aria-hidden="true">
          {initials(name)}
        </span>
        <span className={styles.name}>{name}</span>
        <Icon name="chevron-down" size={16} className={cx(styles.chevron, open && styles.chevronOpen)} />
      </button>
      {open && (
        <div className={styles.menu} role="menu" aria-label="Account">
          <div className={styles.menuHead}>
            <span className={styles.avatarLarge} aria-hidden="true">
              {initials(name)}
            </span>
            <div>
              <div className={styles.menuName}>{name}</div>
              <div className={styles.menuRole}>
                {roleLabel(identity)}
                {identity.corpCd ? ` · ${identity.corpCd}` : ''}
              </div>
            </div>
          </div>
          {home && (
            <Link role="menuitem" className={styles.menuItem} to={home}>
              <Icon name="luggage" size={18} />
              Home
            </Link>
          )}
          <button type="button" role="menuitem" className={styles.menuItem} onClick={logout}>
            <Icon name="logout" size={18} />
            Sign out
          </button>
        </div>
      )}
    </div>
  );
}

function Footer({ items }: { items: NavItem[] }) {
  const { identity, login } = useAuth();
  return (
    <footer className={styles.footer} data-noprint>
      <div className={styles.footerInner}>
        <div className={styles.footerBrand}>
          <BrandLogo size={40} tone="light" />
          <p className={styles.footerLine}>Your trips, bookings and refunds in one place.</p>
          <p className={styles.footerMade}>
            <Icon name="sparkle" size={16} /> Made for travellers.
          </p>
        </div>
        <nav aria-label="Your account" className={styles.footerCol}>
          <h2 className={styles.footerHead}>Your account</h2>
          {identity ? (
            items.map((item) => (
              <Link key={item.to} to={item.to}>
                {item.label}
              </Link>
            ))
          ) : (
            <button type="button" className={styles.footerLink} onClick={login}>
              Sign in
            </button>
          )}
        </nav>
        <div className={styles.footerCol}>
          <h2 className={styles.footerHead}>Help</h2>
          <p>Ask BYT about baggage, cancellations and refunds.</p>
          <p>Sign in to chat with Ask BYT from any page.</p>
        </div>
      </div>
      <div className={styles.footerSmall}>
        <p>© 2026 BakeYourTrip. Flights are operated by our airline partners: {AIRLINES.map((a) => a.name).join(', ')}.</p>
      </div>
    </footer>
  );
}

export default function Layout({ children }: { children: ReactNode }) {
  const { identity, login, logout, hasRole } = useAuth();
  const { pathname } = useLocation();
  const [menu, setMenu] = useState(false);
  const items = NAV.filter((item) => hasRole(...item.roles));

  useEffect(() => setMenu(false), [pathname]);

  return (
    <div className={styles.shell} data-area="consumer">
      <a className={styles.skip} href="#main">
        Skip to content
      </a>
      <header className={styles.header} data-noprint>
        <div className={styles.bar}>
          <Link to="/" className={styles.brand} aria-label="BakeYourTrip home">
            <BrandLogo size={36} tone="dark" />
          </Link>
          <nav aria-label="Main" className={styles.nav}>
            {items.map((item) => (
              <NavLink key={item.to} to={item.to} className={({ isActive }) => cx(styles.link, isActive && styles.active)}>
                <Icon name={item.icon} size={18} />
                {item.label}
              </NavLink>
            ))}
          </nav>
          <div className={styles.actions}>
            {identity ? (
              <AccountMenu />
            ) : (
              <button type="button" className={styles.signIn} onClick={login}>
                <Icon name="user" size={18} />
                Sign in
              </button>
            )}
            <button
              type="button"
              className={styles.menuToggle}
              aria-expanded={menu}
              aria-controls="mobile-menu"
              aria-label={menu ? 'Close menu' : 'Open menu'}
              onClick={() => setMenu((v) => !v)}
            >
              <Icon name={menu ? 'close' : 'menu'} size={24} />
            </button>
          </div>
        </div>
        {menu && (
          <nav id="mobile-menu" aria-label="Menu" className={styles.mobileMenu}>
            {items.map((item) => (
              <NavLink key={item.to} to={item.to} className={({ isActive }) => cx(styles.mobileLink, isActive && styles.active)}>
                <Icon name={item.icon} size={22} />
                {item.label}
              </NavLink>
            ))}
            {identity ? (
              <button type="button" className={styles.mobileLink} onClick={logout}>
                <Icon name="logout" size={22} />
                Sign out
              </button>
            ) : (
              <button type="button" className={styles.mobileLink} onClick={login}>
                <Icon name="user" size={22} />
                Sign in
              </button>
            )}
          </nav>
        )}
      </header>
      <main id="main" key={pathname} className={styles.main}>
        {children}
      </main>
      <Footer items={items} />
      {identity && (
        <div data-noprint>
          <AskBytWidget />
        </div>
      )}
    </div>
  );
}
