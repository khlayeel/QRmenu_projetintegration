import { useCallback, useEffect, useMemo, useState } from 'react';
import { createOrder, fetchOrder } from './api';
import { CAFE_SLUG, TABLE_TOKEN } from './config';
import { translations } from './data/i18n';
import { readLang, saveLang } from './lib/lang';
import useCart from './lib/useCart';
import Header from './components/Header';
import SearchBar from './components/SearchBar';
import CategoryTabs from './components/CategoryTabs';
import MenuSection from './components/MenuSection';
import ProductDetail from './components/ProductDetail';
import CartBar from './components/CartBar';
import CartSheet from './components/CartSheet';
import OrderTracker from './components/OrderTracker';

const ORDER_KEY = `qr-menu-order-${TABLE_TOKEN}`;
const FINAL = ['done', 'cancelled'];

const storedOrderId = () => {
  try {
    return Number(sessionStorage.getItem(ORDER_KEY)) || null;
  } catch {
    return null;
  }
};
const storeOrderId = (id) => {
  try {
    if (id) sessionStorage.setItem(ORDER_KEY, String(id));
    else sessionStorage.removeItem(ORDER_KEY);
  } catch {
    /* stockage indisponible */
  }
};

export default function MenuView({ cafe, categories, products, table, onStale }) {
  const [lang, setLang] = useState(readLang);
  const [query, setQuery] = useState('');
  const [selectedId, setSelectedId] = useState(null); // null = "Tous"
  const [activeId, setActiveId] = useState(null); // section visible au scroll
  const [detail, setDetail] = useState(null);
  const [progress, setProgress] = useState(0);
  const [sheet, setSheet] = useState(null); // null | 'cart' | 'tracker'
  const [order, setOrder] = useState(null);
  const [orderId, setOrderId] = useState(storedOrderId);
  const [offline, setOffline] = useState(false);
  const t = translations[lang];
  const canOrder = Boolean(table) && table !== 'invalid';
  const tableInfo = canOrder ? table : null;
  const cart = useCart(`qr-menu-cart-${TABLE_TOKEN}`, products);

  // Langue + direction (RTL pour l'arabe)
  useEffect(() => {
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === 'ar' ? 'rtl' : 'ltr';
    saveLang(lang);
  }, [lang]);

  // Suivi de la commande : on interroge l'API toutes les 4 s tant qu'elle n'est ni servie ni refusée.
  const finished = order ? FINAL.includes(order.status) : false;
  useEffect(() => {
    if (!orderId || finished || !canOrder) return undefined;
    let stopped = false;
    const tick = async () => {
      try {
        const o = await fetchOrder(CAFE_SLUG, orderId, TABLE_TOKEN);
        if (!stopped) {
          setOrder(o);
          setOffline(false);
        }
      } catch (e) {
        if (stopped) return;
        if (e.code === 'not-found') {
          storeOrderId(null);
          setOrderId(null);
          setOrder(null);
        } else {
          setOffline(true);
        }
      }
    };
    tick();
    const timer = setInterval(tick, 4000);
    return () => {
      stopped = true;
      clearInterval(timer);
    };
  }, [orderId, finished, canOrder]);

  const send = async (note) => {
    try {
      const created = await createOrder(CAFE_SLUG, {
        tableToken: TABLE_TOKEN,
        note,
        items: cart.lines.map((l) => ({ productId: l.product.id, quantity: l.quantity })),
      });
      storeOrderId(created.id);
      setOrderId(created.id);
      setOrder(created);
      cart.clear();
      setSheet('tracker');
    } catch (e) {
      if (e.code === 'unavailable') onStale();
      throw e;
    }
  };

  const newOrder = () => {
    storeOrderId(null);
    setOrderId(null);
    setOrder(null);
    setSheet(null);
  };

  // Barre de progression du scroll
  useEffect(() => {
    const onScroll = () => {
      const max = document.documentElement.scrollHeight - window.innerHeight;
      setProgress(max > 0 ? (window.scrollY / max) * 100 : 0);
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return products.filter((p) => {
      const inCategory = selectedId === null || p.categoryId === selectedId;
      const inSearch =
        !q ||
        Object.values(p.name).some((n) => n.toLowerCase().includes(q)) ||
        Object.values(p.description).some((d) => d.toLowerCase().includes(q));
      return inCategory && inSearch;
    });
  }, [products, query, selectedId]);

  // Sections : groupées par catégorie, ou liste unique si recherche / filtre
  const sections = useMemo(() => {
    if (selectedId === null && !query.trim()) {
      return categories
        .map((c) => ({
          id: c.id,
          title: c.name[lang],
          items: filtered.filter((p) => p.categoryId === c.id),
        }))
        .filter((s) => s.items.length > 0);
    }
    const cat = categories.find((c) => c.id === selectedId);
    return [{ id: null, title: cat && !query.trim() ? cat.name[lang] : t.results, items: filtered }];
  }, [categories, filtered, selectedId, query, lang, t.results]);

  const handleSelect = (id) => {
    setSelectedId(id);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleVisible = useCallback((id) => setActiveId(id), []);
  const closeDetail = useCallback(() => setDetail(null), []);
  const closeSheet = useCallback(() => setSheet(null), []);
  const detailProduct = detail ? products.find((p) => p.id === detail.id) || detail : null;

  return (
    <div className="menu-container">
      <div className="scroll-progress" style={{ width: `${progress}%` }} aria-hidden="true" />

      <Header cafe={cafe} lang={lang} onLangChange={setLang} table={tableInfo} />
      {!canOrder && <p className="banner" role="note">{table === 'invalid' ? t.badTable : t.scanToOrder}</p>}
      <SearchBar value={query} onChange={setQuery} placeholder={t.search} />
      <CategoryTabs
        categories={categories}
        selectedId={selectedId}
        activeId={activeId}
        onSelect={handleSelect}
        lang={lang}
      />

      <main className="menu-content">
        <div className="menu-intro">
          <div>
            <span className="eyebrow">{t.menu}</span>
            <h2>{t.discover}</h2>
          </div>
          <span className="results-count">
            {filtered.length} {filtered.length === 1 ? t.article : t.articles}
          </span>
        </div>

        <div className="products-grid">
          {filtered.length === 0 ? (
            <div className="empty-state">
              <div className="empty-state-icon">⌕</div>
              <h3>{t.noResults}</h3>
              <p>{t.tryAgain}</p>
            </div>
          ) : (
            sections.map((s) => (
              <MenuSection
                key={`${s.id}-${selectedId}-${query ? 'q' : ''}`}
                id={s.id}
                title={s.title}
                products={s.items}
                lang={lang}
                qty={cart.qty}
                canOrder={canOrder}
                onChange={cart.change}
                onOpen={setDetail}
                onVisible={selectedId === null && !query.trim() ? handleVisible : undefined}
              />
            ))
          )}
        </div>
      </main>

      <footer className="menu-footer">
        <strong>{cafe.name[lang]}</strong>
        <p>
          {t.digital} · {t.address}
        </p>
      </footer>

      {canOrder && (
        <CartBar lang={lang} count={cart.count} total={cart.total} activeOrder={order} onOpenCart={() => setSheet('cart')} onOpenTracker={() => setSheet('tracker')} />
      )}

      {detailProduct && (
        <ProductDetail
          product={detailProduct}
          lang={lang}
          quantity={cart.qty[detailProduct.id] || 0}
          canOrder={canOrder}
          onChange={cart.change}
          onClose={closeDetail}
        />
      )}
      {sheet === 'cart' && (
        <CartSheet lang={lang} table={tableInfo} lines={cart.lines} total={cart.total} onChange={cart.change} onClose={closeSheet} onSend={send} />
      )}
      {sheet === 'tracker' && order && (
        <OrderTracker lang={lang} order={order} table={tableInfo} offline={offline} onClose={closeSheet} onNewOrder={newOrder} />
      )}
    </div>
  );
}
