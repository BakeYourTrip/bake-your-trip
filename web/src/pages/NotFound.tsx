import { Link } from 'react-router-dom';
import { NotFoundArt } from '../art/Illustrations';
import EmptyState from '../components/EmptyState';
import { cx } from '../lib/cx';
import { usePageTitle } from '../lib/usePageTitle';
import ui from '../styles/ui.module.css';

export default function NotFound() {
  usePageTitle('Page not found');
  return (
    <div className={ui.pageNarrow}>
      <EmptyState title="This page does not exist." art={<NotFoundArt />}>
        <p>Check the address, or start from the home page.</p>
        <Link className={cx(ui.btn, ui.btnLg, ui.primary)} to="/">
          Back to start
        </Link>
      </EmptyState>
    </div>
  );
}
