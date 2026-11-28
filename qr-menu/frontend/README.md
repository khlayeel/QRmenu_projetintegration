# Page client (React + Vite)

Dossier `frontend/`. Voir le `README.md` à la racine du projet pour lancer l'ensemble.

    npm install
    npm run dev          # http://localhost:5173/?cafe=bahri&table=<jeton de la table>
    npm run build        # version de production dans dist/

Sans `table=<jeton>` dans l'adresse, le menu s'affiche en lecture seule (pas de commande possible).
`VITE_API_URL` (dans `.env`, facultatif) force l'adresse de l'API ; sinon la page vise le même ordinateur, port 8000.

Fichiers (tous dans `src/`) : `App.jsx` charge le menu et la table · `MenuView.jsx` assemble la page, le panier et le suivi ·
`api.js` appels à l'API · `lib/useCart.js` panier · `components/` morceaux d'écran · `data/i18n.js` textes FR/AR/EN · `styles/menu.css` design.
