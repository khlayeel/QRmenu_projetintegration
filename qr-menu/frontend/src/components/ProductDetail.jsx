import { useEffect, useRef } from 'react';
import { formatPrice, translations } from '../data/i18n';
import Qty from './Qty';

export default function ProductDetail({ product, lang, quantity = 0, canOrder = false, onChange, onClose }) {
  const t = translations[lang];
  const closeRef = useRef(null);

  useEffect(() => {
    document.body.classList.add('detail-open');
    closeRef.current?.focus();
    const onKey = (e) => e.key === 'Escape' && onClose();
    document.addEventListener('keydown', onKey);
    return () => {
      document.body.classList.remove('detail-open');
      document.removeEventListener('keydown', onKey);
    };
  }, [onClose]);

  return (
    <div className="product-detail" role="dialog" aria-modal="true" aria-labelledby="detail-name">
      <button className="detail-backdrop" type="button" aria-label={t.close} onClick={onClose} />
      <article className="detail-sheet">
        <button ref={closeRef} className="detail-close" type="button" aria-label={t.close} onClick={onClose}>
          &times;
        </button>
        <img
          className="detail-image"
          src={product.image}
          alt={product.name[lang]}
          onError={(e) => {
            if (e.currentTarget.src !== product.fallback) e.currentTarget.src = product.fallback;
          }}
        />
        <div className="detail-content">
          <span className="detail-status">{t.available}</span>
          <h2 id="detail-name">{product.name[lang]}</h2>
          <p>{product.description[lang]}</p>
          <strong className="detail-price">{formatPrice(product.price)}</strong>
          {canOrder && product.available && (
            <div className="detail-order">
              {quantity === 0 ? (
                <button type="button" className="btn-order" onClick={() => onChange(product.id, 1)}>{t.addToOrder}</button>
              ) : (
                <Qty quantity={quantity} onChange={(d) => onChange(product.id, d)} t={t} name={product.name[lang]} size="lg" />
              )}
            </div>
          )}
        </div>
      </article>
    </div>
  );
}
