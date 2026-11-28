import { formatPrice, translations } from '../data/i18n';

// Barre fixe en bas de l'écran : le panier, ou le suivi de la commande en cours.
export default function CartBar({ lang, count, total, activeOrder, onOpenCart, onOpenTracker }) {
  const t = translations[lang];
  if (count > 0) {
    return (
      <div className="dock">
        <button type="button" className="dock-btn" onClick={onOpenCart}>
          <span className="dock-count">{count}</span>
          <span className="dock-label">{t.viewOrder}</span>
          <span className="dock-total">{formatPrice(total)}</span>
        </button>
      </div>
    );
  }
  if (activeOrder) {
    return (
      <div className="dock">
        <button type="button" className="dock-btn dock-btn--track" onClick={onOpenTracker}>
          <span className="dock-pulse" aria-hidden="true" />
          <span className="dock-label">{t.orderNo}{activeOrder.id}</span>
          <span className="dock-total">{t[`s_${activeOrder.status}`] || ''}</span>
        </button>
      </div>
    );
  }
  return null;
}
