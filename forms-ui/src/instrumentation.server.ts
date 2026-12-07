import * as Sentry from '@sentry/sveltekit';

// Disabled while SENTRY_DSN is empty (local dev).
Sentry.init({
	dsn: process.env.SENTRY_DSN || undefined,
	environment: process.env.SENTRY_ENVIRONMENT || 'local',
	tracesSampleRate: process.env.NODE_ENV === 'production' ? 0.1 : 1.0
});
