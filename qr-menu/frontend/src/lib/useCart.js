import { useCallback, useEffect, useMemo, useState } from 'react';

// Panier gardé dans sessionStorage : on ne perd rien si la page se recharge, et il disparaît à la fermeture de l'onglet.
const read = (key) => {
  try {
    const parsed = JSON.parse(sessionStorage.getItem(key) || '{}');
    return parsed && typeof parsed === 'object' ? parsed : {};
  } catch {
    return {};
  }
};

export default function useCart(storageKey, products) {
  const [qty, setQty] = useState(() => read(storageKey));

  useEffect(() => {
    try {
      sessionStorage.setItem(storageKey, JSON.stringify(qty));
    } catch {
      /* stockage indisponible : le panier reste en mémoire */
    }
  }, [storageKey, qty]);

  const change = useCallback((id, delta) => {
    setQty((cur) => {
      const next = Math.max(0, Math.min(20, (cur[id] || 0) + delta));
      const copy = { ...cur };
      if (next === 0) delete copy[id];
      else copy[id] = next;
      return copy;
    });
  }, []);

  const clear = useCallback(() => setQty({}), []);

  // Seuls les produits encore disponibles comptent (le gérant peut en retirer un pendant que le client choisit).
  const lines = useMemo(() => {
    const byId = new Map(products.map((p) => [p.id, p]));
    return Object.entries(qty)
      .map(([id, quantity]) => ({ product: byId.get(Number(id)), quantity }))
      .filter((l) => l.product && l.product.available);
  }, [qty, products]);

  const count = lines.reduce((n, l) => n + l.quantity, 0);
  const total = lines.reduce((n, l) => n + l.quantity * l.product.price, 0);
  return { lines, count, total, qty, change, clear };
}
