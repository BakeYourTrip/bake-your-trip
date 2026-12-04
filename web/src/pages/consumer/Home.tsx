import { Navigate } from 'react-router-dom';
import AirlineLogo from '../../art/AirlineLogo';
import { AIRLINES } from '../../art/airlines';
import CityArt from '../../art/CityArt';
import { cityMeta } from '../../art/cities';
import HeroScene from '../../art/HeroScene';
import Icon, { type IconName } from '../../art/Icon';
import { FeatureArt } from '../../art/Illustrations';
import { useAuth } from '../../auth/AuthContext';
import { homePath } from '../../auth/roles';
import { NoAccess } from '../../auth/RequireRole';
import { AIRPORTS } from '../../lib/airports';
import { cx } from '../../lib/cx';
import { usePageTitle } from '../../lib/usePageTitle';
import ui from '../../styles/ui.module.css';
import styles from './Home.module.css';

const FEATURES: Array<{ kind: 'fare' | 'refund' | 'chat' | 'business'; icon: IconName; title: string; text: string }> = [
  { kind: 'fare', icon: 'plane', title: 'Live flight status', text: 'See whether each flight on your trip is on time, delayed or cancelled.' },
  { kind: 'refund', icon: 'refund', title: 'Refunds you can follow', text: 'After a cancellation, see the refund amount and where it stands.' },
  { kind: 'chat', icon: 'chat', title: 'Help from Ask BYT', text: 'Ask about baggage, cancellations and refunds from any page.' },
  { kind: 'business', icon: 'briefcase', title: 'BakeYourTrip for Business', text: 'Travel admins see every booking made for their company.' },
];

/** The signed-out front page. Signed-in people go straight to the page for their role. */
export default function Home() {
  const { identity, login } = useAuth();
  usePageTitle('Welcome');

  if (identity) {
    const target = homePath(identity);
    return target ? <Navigate to={target} replace /> : <NoAccess />;
  }

  return (
    <div className={styles.home}>
      <section className={styles.hero} aria-labelledby="home-title">
        <div className={styles.art}>
          <HeroScene variant="dawn" />
        </div>
        <div className={styles.scrim} />
        <div className={styles.heroInner}>
          <h1 id="home-title" className={styles.title}>
            Your trips, in one place
          </h1>
          <p className={styles.subline}>See your bookings, follow your flights and track your refunds.</p>
          <ul className={styles.perks}>
            <li>
              <Icon name="plane" size={18} /> Live flight status
            </li>
            <li>
              <Icon name="refund" size={18} /> Track your refund after you cancel
            </li>
            <li>
              <Icon name="chat" size={18} /> Ask BYT for quick help
            </li>
          </ul>
          <div>
            <button type="button" className={cx(ui.btn, ui.btnLg, ui.primary)} onClick={login}>
              <Icon name="user" size={20} />
              Sign in
            </button>
          </div>
        </div>
      </section>

      <section className={styles.section} aria-labelledby="explore-title">
        <div className={styles.sectionHead}>
          <h2 id="explore-title">Where our travellers fly</h2>
          <p className={styles.sectionNote}>Thirteen airports across India, Dubai, Singapore and London.</p>
        </div>
        <ul className={styles.mosaic}>
          {AIRPORTS.map((airport, i) => {
            const meta = cityMeta(airport.code);
            return (
              <li key={airport.code} className={cx(styles.tile, i === 0 && styles.tileBig)}>
                <div className={styles.tileButton}>
                  <CityArt code={airport.code} className={styles.tileSvg} />
                  <span className={styles.tileText}>
                    <span className={styles.tileCity}>{airport.city}</span>
                    <span className={styles.tileMeta}>
                      {airport.code}, {meta.country}
                    </span>
                    {i === 0 && <span className={styles.tileTag}>{meta.tagline}</span>}
                  </span>
                </div>
              </li>
            );
          })}
        </ul>
      </section>

      <section className={styles.section} aria-labelledby="partners-title">
        <div className={styles.sectionHead}>
          <h2 id="partners-title">Our airline partners</h2>
          <p className={styles.sectionNote}>Five airlines, one place to follow your trips.</p>
        </div>
        <ul className={styles.partners}>
          {AIRLINES.map((a) => (
            <li key={a.code} className={styles.partner} style={{ ['--tint' as string]: a.tint }}>
              <AirlineLogo code={a.code} variant="full" size={44} />
            </li>
          ))}
        </ul>
      </section>

      <section className={styles.section} aria-labelledby="why-title">
        <div className={styles.sectionHead}>
          <h2 id="why-title">Why travel with BakeYourTrip</h2>
        </div>
        <ul className={styles.features}>
          {FEATURES.map((f) => (
            <li key={f.title} className={styles.feature}>
              <div className={styles.featureArt}>
                <FeatureArt kind={f.kind} />
              </div>
              <div className={styles.featureIcon}>
                <Icon name={f.icon} size={22} />
              </div>
              <h3>{f.title}</h3>
              <p>{f.text}</p>
            </li>
          ))}
        </ul>
      </section>

      <section className={styles.section} aria-labelledby="biz-title">
        <div className={cx(ui.bizBand, styles.biz)}>
          <div className={styles.bizArt}>
            <HeroScene variant="night" plane={false} />
          </div>
          <div className={styles.bizScrim} />
          <div className={styles.bizText}>
            <h2 id="biz-title">BakeYourTrip for Business</h2>
            <p>Travel admins see every booking made for their company, with live flight and refund status.</p>
            <button type="button" className={cx(ui.btn, ui.btnLg, ui.primary)} onClick={login}>
              <Icon name="briefcase" size={20} />
              Sign in
            </button>
          </div>
        </div>
      </section>

      <section className={styles.section} aria-labelledby="close-title">
        <div className={styles.closing}>
          <div>
            <h2 id="close-title">Ready when you are</h2>
            <p>Sign in to see your trips.</p>
          </div>
          <button type="button" className={cx(ui.btn, ui.btnLg, ui.primary)} onClick={login}>
            <Icon name="user" size={20} strokeWidth={2.2} />
            Sign in
          </button>
        </div>
      </section>
    </div>
  );
}
