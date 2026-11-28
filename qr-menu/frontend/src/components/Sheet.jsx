import { useEffect, useRef } from 'react';

// Feuille qui monte du bas de l'écran (panier, détail produit, suivi). Échap ou clic à côté pour fermer.
export default function Sheet({ label, closeLabel, onClose, children, tall = false }) {
  const closeRef = useRef(null);

  useEffect(() => {
    document.body.classList.add('sheet-open');
    closeRef.current?.focus();
    const onKey = (e) => e.key === 'Escape' && onClose();
    document.addEventListener('keydown', onKey);
    return () => {
      document.body.classList.remove('sheet-open');
      document.removeEventListener('keydown', onKey);
    };
  }, [onClose]);

  return (
    <div className="sheet-layer" role="dialog" aria-modal="true" aria-label={label}>
      <button className="sheet-backdrop" type="button" aria-label={closeLabel} onClick={onClose} tabIndex={-1} />
      <div className={`sheet ${tall ? 'sheet--tall' : ''}`}>
        <button ref={closeRef} className="sheet-close" type="button" aria-label={closeLabel} onClick={onClose}>
          <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18" stroke="currentColor" strokeWidth="2" strokeLinecap="round" /></svg>
        </button>
        {children}
      </div>
    </div>
  );
}
