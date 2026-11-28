import useReveal from '../hooks/useReveal';
import { formatPrice, translations } from '../data/i18n';
import Qty from './Qty';

export default function ProductCard({ product, lang, quantity = 0, canOrder = false, onChange, onOpen }) {
  const t = translations[lang];
  const [ref, visible] = useReveal();
  const { available } = product;

  const handleKey = (e) => {
    if (available && (e.key === 'Enter' || e.key === ' ')) {
      e.preventDefault();
      onOpen(product);
    }
  };

  return (
    <article
      ref={ref}
      className={`product-card ${visible ? 'is-visible' : ''} ${available ? '' : 'unavailable'}`}
      tabIndex={available ? 0 : -1}
      aria-disabled={!available}
      onClick={() => available && onOpen(product)}
      onKeyDown={handleKey}
    >
      <div className="product-media">
        <img
          className="product-image"
          src={product.image}
          alt={product.name[lang]}
          loading="lazy"
          onError={(e) => {
            if (e.currentTarget.src !== product.fallback) e.currentTarget.src = product.fallback;
          }}
        />
        {!available && <div className="product-badge">{t.unavailable}</div>}
      </div>
      <div className="product-info">
        <div className="product-header">
          <h3 className="product-name">{product.name[lang]}</h3>
          <div className="product-price">{formatPrice(product.price)}</div>
        </div>
        <p className="product-description">{product.description[lang]}</p>
        <div className="product-footer">
          <div className={`product-availability ${available ? '' : 'unavailable'}`}>
            {available ? `✓ ${t.available}` : `✗ ${t.unavailable}`}
          </div>
          {canOrder && available && (
            // Les clics et touches du bouton ne doivent pas ouvrir la fiche détail de la carte.
            <div className="product-order" onClick={(e) => e.stopPropagation()} onKeyDown={(e) => e.stopPropagation()}>
              <Qty quantity={quantity} onChange={(d) => onChange(product.id, d)} t={t} name={product.name[lang]} />
            </div>
          )}
        </div>
      </div>
    </article>
  );
}
