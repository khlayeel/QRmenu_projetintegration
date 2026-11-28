import { useState } from 'react';
import { formatPrice, translations } from '../data/i18n';
import Sheet from './Sheet';
import Qty from './Qty';

export default function CartSheet({ lang, table, lines, total, onChange, onClose, onSend }) {
  const t = translations[lang];
  const [note, setNote] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  const send = async () => {
    setSending(true);
    setError('');
    try {
      await onSend(note);
    } catch (e) {
      const key = { 'bad-table': 'errTable', unavailable: 'errUnavailable', 'too-many': 'errTooMany' }[e.code] || 'errServer';
      setError(t[key]);
      setSending(false);
    }
  };

  return (
    <Sheet label={t.myOrder} closeLabel={t.close} onClose={onClose} tall>
      <div className="sheet-head">
        <h2>{t.myOrder}</h2>
        {table?.number && <span className="table-chip">{t.table} {table.number}</span>}
      </div>

      {lines.length === 0 ? (
        <div className="sheet-empty">
          <strong>{t.empty}</strong>
          <p>{t.emptyHint}</p>
        </div>
      ) : (
        <>
          <ul className="cart-lines">
            {lines.map(({ product, quantity }) => (
              <li key={product.id}>
                <div className="cart-name">
                  <span>{product.name[lang]}</span>
                  <small>{formatPrice(product.price)}</small>
                </div>
                <Qty quantity={quantity} onChange={(d) => onChange(product.id, d)} t={t} name={product.name[lang]} size="sm" />
                <span className="cart-sum">{formatPrice(product.price * quantity)}</span>
              </li>
            ))}
          </ul>

          <label className="note">
            <span>{t.noteLabel}</span>
            <textarea rows="2" maxLength="500" value={note} placeholder={t.notePlaceholder} onChange={(e) => setNote(e.target.value)} />
          </label>

          <div className="cart-total">
            <span>{t.total}</span>
            <strong>{formatPrice(total)}</strong>
          </div>

          {error && <p className="form-error" role="alert">{error}</p>}
          <button type="button" className="btn btn--primary btn--block" onClick={send} disabled={sending}>
            {sending ? t.sending : t.send}
          </button>
        </>
      )}
    </Sheet>
  );
}
