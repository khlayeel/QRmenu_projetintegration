import { useEffect, useRef } from 'react';
import ProductCard from './ProductCard';
import { translations } from '../data/i18n';

export default function MenuSection({ id, title, products, lang, qty = {}, canOrder = false, onChange, onOpen, onVisible }) {
  const t = translations[lang];
  const ref = useRef(null);

  // Met à jour l'onglet actif pendant le défilement.
  useEffect(() => {
    if (!onVisible || !ref.current || !('IntersectionObserver' in window)) return undefined;
    const observer = new IntersectionObserver(
      ([entry]) => entry.isIntersecting && onVisible(id),
      { rootMargin: '-28% 0px -58% 0px' }
    );
    observer.observe(ref.current);
    return () => observer.disconnect();
  }, [id, onVisible]);

  return (
    <section className="category-section" ref={ref} id={id ? `category-${id}` : undefined}>
      <div className="category-heading">
        <h3>{title}</h3>
        <span>
          {products.length} {products.length === 1 ? t.article : t.articles}
        </span>
      </div>
      <div className="product-rail">
        {products.map((p) => (
          <ProductCard key={p.id} product={p} lang={lang} quantity={qty[p.id] || 0} canOrder={canOrder} onChange={onChange} onOpen={onOpen} />
        ))}
      </div>
    </section>
  );
}
