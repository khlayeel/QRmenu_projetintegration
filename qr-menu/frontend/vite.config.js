import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// host: true  ->  la page est aussi joignable depuis un téléphone sur le même Wi-Fi (http://<IP du PC>:5173).
export default defineConfig({ plugins: [react()], server: { host: true, port: 5173 } });
