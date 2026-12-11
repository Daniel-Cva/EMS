import { redirect } from '@sveltejs/kit';
import { homeFor, readSession } from '#lib/api.js';

export const ssr = false;

export function load({ url }) {
	const session = readSession();
	const path = url.pathname;
	const workspace = /^\/(admin|manager)(?:\/|$)/.exec(path)?.[1];
	if (path === '/auth/login' && session) redirect(303, homeFor(session.role));
	if (path === '/' || workspace) {
		if (!session) redirect(303, '/auth/login');
		if (!workspace || '/' + workspace !== homeFor(session.role))
			redirect(303, homeFor(session.role));
	}
	return { session };
}
