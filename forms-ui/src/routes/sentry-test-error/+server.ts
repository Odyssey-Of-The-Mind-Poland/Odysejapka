// TEMPORARY: production Sentry verification, removed in the next commit.
export const GET = () => {
	throw new Error('Sentry sourcemap test error ' + Date.now());
};
