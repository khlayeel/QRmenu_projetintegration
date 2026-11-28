// Le café et la table viennent de l'URL du QR code :  /?cafe=bahri&table=<jeton de la table>
const params = new URLSearchParams(window.location.search);
export const CAFE_SLUG = params.get('cafe') || 'bahri';
export const TABLE_TOKEN = params.get('table') || '';
