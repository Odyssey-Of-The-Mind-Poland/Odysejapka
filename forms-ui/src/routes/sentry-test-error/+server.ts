// TEMPORARY: production Sentry verification, removed in the next commit.
export const GET = () => {
	throw new Error('Sentry production test error ' + Date.now());
};
