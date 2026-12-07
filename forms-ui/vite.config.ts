import tailwindcss from '@tailwindcss/vite';
import { sveltekit } from '@sveltejs/kit/vite';
import { sentrySvelteKit } from '@sentry/sveltekit/vite';
import { defineConfig } from 'vite';

export default defineConfig({
	plugins: [
		// Uploads source maps to Sentry when SENTRY_AUTH_TOKEN is set (CI image build); no-op otherwise.
		sentrySvelteKit({
			org: 'odyssey-of-the-mind-poland',
			project: 'frontend',
			authToken: process.env.SENTRY_AUTH_TOKEN
		}),
		tailwindcss(),
		sveltekit()
	],
	preview: {
		allowedHosts: ['grzybek.snet.ovh']
	},
	server: {
		port: 5172,
		proxy: {
			'/ws': {
				target: 'http://localhost:8081',
				ws: true,
				changeOrigin: true
			}
		}
	}
});
