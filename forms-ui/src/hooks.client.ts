import * as Sentry from '@sentry/sveltekit';
import { env } from '$env/dynamic/public';

// Disabled while PUBLIC_SENTRY_DSN is empty (local dev).
Sentry.init({
	dsn: env.PUBLIC_SENTRY_DSN || undefined,
	environment: env.PUBLIC_SENTRY_ENVIRONMENT || 'production',
	tracesSampleRate: import.meta.env.DEV ? 1.0 : 0.1,
	integrations: [Sentry.replayIntegration()],
	replaysSessionSampleRate: 0.1,
	replaysOnErrorSampleRate: 1.0
});

export const handleError = Sentry.handleErrorWithSentry();
