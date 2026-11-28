// Bouton « + » quand l'article n'est pas dans la commande, sinon « − 2 + ».
export default function Qty({ quantity, onChange, t, name, size = 'md' }) {
  if (quantity === 0) {
    return (
      <button type="button" className={`qty-add qty-add--${size}`} onClick={() => onChange(1)} aria-label={`${t.add} ${name}`}>
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M12 5v14M5 12h14" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" /></svg>
      </button>
    );
  }
  return (
    <div className={`qty qty--${size}`} role="group" aria-label={name}>
      <button type="button" onClick={() => onChange(-1)} aria-label={`${t.remove} ${name}`}>
        <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true"><path d="M5 12h14" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" /></svg>
      </button>
      <output aria-live="polite">{quantity}</output>
      <button type="button" onClick={() => onChange(1)} aria-label={`${t.add} ${name}`}>
        <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true"><path d="M12 5v14M5 12h14" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" /></svg>
      </button>
    </div>
  );
}
