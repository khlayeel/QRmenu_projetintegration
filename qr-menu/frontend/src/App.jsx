import { useCallback, useEffect, useMemo, useState } from 'react';
import { fetchMenu, fetchTable } from './api';
import { CAFE_SLUG, TABLE_TOKEN } from './config';
import { fallbackFor } from './data/fallbacks';
import MenuView from './MenuView';

// Le café et la table viennent de l'URL du QR code : /?cafe=bahri&table=<jeton de la table>  (voir config.js)
export default function App() {
  const [state, setState] = useState({ status: 'loading', data: null, table: null });
  const [attempt, setAttempt] = useState(0);

  // silent = true : on remet le menu à jour sans écran de chargement (ex. un produit vient de devenir indisponible).
  const load = useCallback(async (silent) => {
    if (!silent) setState({ status: 'loading', data: null, table: null });
    try {
      const [data, table] = await Promise.all([
        fetchMenu(CAFE_SLUG),
        TABLE_TOKEN ? fetchTable(CAFE_SLUG, TABLE_TOKEN).catch((e) => (e.code === 'bad-table' ? 'invalid' : Promise.reject(e))) : null,
      ]);
      setState({ status: 'ready', data, table });
    } catch (e) {
      if (!silent) setState({ status: e.code === 'not-found' ? 'not-found' : 'error', data: null, table: null });
    }
  }, []);

  useEffect(() => {
    load(false);
  }, [attempt, load]);

  // Au retour sur l'onglet, on relit le menu : la disponibilité a pu changer.
  useEffect(() => {
    const onVisible = () => document.visibilityState === 'visible' && load(true);
    document.addEventListener('visibilitychange', onVisible);
    return () => document.removeEventListener('visibilitychange', onVisible);
  }, [load]);

  const data = useMemo(() => {
    if (!state.data) return null;
    const index = new Map(state.data.categories.map((c, i) => [c.id, i]));
    return {
      ...state.data,
      products: state.data.products.map((p) => ({ ...p, fallback: fallbackFor(index.get(p.categoryId) ?? 0) })),
    };
  }, [state.data]);

  if (state.status === 'loading') {
    return <div className="menu-container"><p className="state-message" role="status">Chargement du menu…</p></div>;
  }
  if (state.status === 'not-found') {
    return <div className="menu-container"><p className="state-message">Ce café n'existe pas. Vérifiez le QR code.</p></div>;
  }
  if (state.status === 'error') {
    return (
      <div className="menu-container">
        <p className="state-message">Impossible de charger le menu.</p>
        <button className="retry-btn" onClick={() => setAttempt((n) => n + 1)}>Réessayer</button>
      </div>
    );
  }
  return <MenuView {...data} table={state.table} onStale={() => load(true)} />;
}
