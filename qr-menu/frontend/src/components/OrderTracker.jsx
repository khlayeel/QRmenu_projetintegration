import { formatPrice, translations } from '../data/i18n';
import Sheet from './Sheet';

const STEPS = ['new', 'accepted', 'preparing', 'ready', 'done'];

export default function OrderTracker({ lang, order, table, offline, onClose, onNewOrder }) {
  const t = translations[lang];
  const cancelled = order.status === 'cancelled';
  const current = STEPS.indexOf(order.status);
  const finished = cancelled || order.status === 'done';

  return (
    <Sheet label={`${t.orderNo}${order.id}`} closeLabel={t.close} onClose={onClose} tall>
      <div className="sheet-head">
        <h2>{t.orderNo}{order.id}</h2>
        {table?.number && <span className="table-chip">{t.table} {table.number}</span>}
      </div>

      {cancelled ? (
        <div className="track-cancelled" role="status">
          <strong>{t.cancelledTitle}</strong>
          <p>{t.cancelledText}</p>
        </div>
      ) : (
        <ol className="steps" aria-live="polite">
          {STEPS.map((s, i) => (
            <li key={s} className={i < current ? 'is-past' : i === current ? 'is-now' : ''} aria-current={i === current ? 'step' : undefined}>
              <span className="step-dot" aria-hidden="true" />
              <div>
                <strong>{t[`s_${s}`]}</strong>
                {i === current && <p>{t[`d_${s}`]}</p>}
              </div>
            </li>
          ))}
        </ol>
      )}

      {offline && !finished && <p className="form-error" role="status">{t.trackError}</p>}

      <details className="recap">
        <summary>{t.items}</summary>
        <ul>
          {order.items.map((it, i) => (
            <li key={i}>
              <span>{it.quantity} × {it.name[lang] || it.name.fr || it.name.en || it.name.ar}</span>
              <span>{formatPrice(it.unitPrice * it.quantity)}</span>
            </li>
          ))}
          {order.note && <li className="recap-note">{order.note}</li>}
          <li className="recap-total"><span>{t.total}</span><span>{formatPrice(order.total)}</span></li>
        </ul>
      </details>

      {finished && <button type="button" className="btn btn--primary btn--block" onClick={onNewOrder}>{t.newOrder}</button>}
    </Sheet>
  );
}
