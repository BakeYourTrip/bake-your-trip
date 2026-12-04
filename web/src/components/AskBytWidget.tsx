import { useEffect, useRef, useState, type FormEvent } from 'react';
import { matchPath, useLocation } from 'react-router-dom';
import { useAsk } from '../api/hooks';
import Icon from '../art/Icon';
import Mascot from '../art/Mascot';
import { cx } from '../lib/cx';
import { newSessionId } from '../lib/format';
import ui from '../styles/ui.module.css';
import styles from './AskBytWidget.module.css';

const SESSION_KEY = 'byt.ask.session';

const QUICK_REPLIES = ['How do refunds work?', 'How do I cancel?', 'Baggage allowance', 'Change my flight'];

interface Message {
  id: number;
  from: 'user' | 'bot';
  text: string;
  source?: string;
}

function sessionId(): string {
  try {
    const existing = sessionStorage.getItem(SESSION_KEY);
    if (existing) return existing;
    const created = newSessionId();
    sessionStorage.setItem(SESSION_KEY, created);
    return created;
  } catch {
    return newSessionId();
  }
}

/** The PNR on screen, so the assistant can answer about that booking. */
function currentPnr(pathname: string): string | undefined {
  const match = matchPath('/trips/:pnr', pathname) ?? matchPath('/support/bookings/:pnr', pathname);
  return match?.params.pnr;
}

const SOURCE_NOTES: Record<string, string> = {
  fallback: 'Standard answer from our help centre',
  legacy: 'From our help centre',
};

const GREETING: Message = {
  id: 0,
  from: 'bot',
  text: 'Hi, I am Ask BYT. Ask me about baggage, cancellations, refunds and changes.',
};

export default function AskBytWidget() {
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState<Message[]>([GREETING]);
  const [text, setText] = useState('');
  const nextId = useRef(1);
  const input = useRef<HTMLInputElement>(null);
  const log = useRef<HTMLDivElement>(null);
  const launcher = useRef<HTMLButtonElement>(null);
  const wasOpen = useRef(false);
  const { pathname } = useLocation();
  const ask = useAsk();
  const sending = ask.isPending;

  useEffect(() => {
    if (open) input.current?.focus();
    else if (wasOpen.current) launcher.current?.focus();
    wasOpen.current = open;
  }, [open]);

  useEffect(() => {
    if (log.current) log.current.scrollTop = log.current.scrollHeight;
  }, [messages, sending]);

  function add(message: Omit<Message, 'id'>) {
    setMessages((current) => [...current, { ...message, id: nextId.current++ }]);
  }

  function send(question: string) {
    const content = question.trim();
    if (!content || sending) return;
    add({ from: 'user', text: content });
    setText('');
    ask.mutate(
      { question: content, sessionId: sessionId(), pnr: currentPnr(pathname) },
      {
        onSuccess: (reply) => add({ from: 'bot', text: reply.answer, source: reply.source }),
        onError: () => add({ from: 'bot', text: 'Ask BYT could not answer. Send your message again.' }),
      },
    );
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    send(text);
  }

  return (
    <div className={styles.widget}>
      {open && (
        <section
          className={styles.panel}
          role="dialog"
          aria-label="Chat with Ask BYT"
          onKeyDown={(e) => {
            if (e.key === 'Escape') setOpen(false);
          }}
        >
          <header className={styles.head}>
            <span className={styles.headAvatar}>
              <Mascot size={44} typing={sending} />
            </span>
            <div className={styles.headText}>
              <h2 className={styles.title}>Ask BYT</h2>
              <p className={styles.subtitle}>Help with baggage, cancellations and refunds.</p>
            </div>
            <button type="button" className={styles.close} onClick={() => setOpen(false)} aria-label="Close chat">
              <Icon name="close" size={22} />
            </button>
          </header>
          <div className={styles.log} ref={log} role="log" aria-live="polite" aria-label="Conversation">
            {messages.map((m) => (
              <div key={m.id} className={cx(styles.row, m.from === 'user' && styles.rowUser)}>
                {m.from === 'bot' && (
                  <span className={styles.avatar}>
                    <Mascot size={30} />
                  </span>
                )}
                <div className={cx(styles.message, m.from === 'user' ? styles.user : styles.buddy)}>
                  <p>{m.text}</p>
                  {m.source && SOURCE_NOTES[m.source] && <p className={styles.source}>{SOURCE_NOTES[m.source]}</p>}
                </div>
              </div>
            ))}
            {sending && (
              <div className={styles.row}>
                <span className={styles.avatar}>
                  <Mascot size={30} typing />
                </span>
                <div className={cx(styles.message, styles.buddy, styles.typingBubble)}>
                  <span className={ui.srOnly} role="status">
                    Ask BYT is typing
                  </span>
                  <span className={styles.dots} aria-hidden="true">
                    <i />
                    <i />
                    <i />
                  </span>
                </div>
              </div>
            )}
          </div>
          <div className={styles.quick} role="group" aria-label="Quick replies">
            {QUICK_REPLIES.map((q) => (
              <button key={q} type="button" className={styles.quickChip} onClick={() => send(q)} disabled={sending}>
                {q}
              </button>
            ))}
          </div>
          <form className={styles.form} onSubmit={submit}>
            <label className={ui.srOnly} htmlFor="ask-input">
              Message to Ask BYT
            </label>
            <input
              id="ask-input"
              ref={input}
              className={cx(ui.input, styles.input)}
              value={text}
              onChange={(e) => setText(e.target.value)}
              placeholder="Type your question"
              autoComplete="off"
            />
            <button type="submit" className={styles.send} disabled={sending || !text.trim()}>
              <Icon name="arrow-right" size={18} strokeWidth={2.4} />
              <span className={ui.srOnly}>Send</span>
            </button>
          </form>
        </section>
      )}
      <button ref={launcher} type="button" className={styles.launcher} onClick={() => setOpen((v) => !v)} aria-expanded={open}>
        <span className={styles.launcherAvatar}>
          <Mascot size={40} />
        </span>
        <span className={styles.launcherText}>Ask BYT</span>
      </button>
    </div>
  );
}
