import { goto } from '$app/navigation';
import { writable } from 'svelte/store';

const sessionKey = 'ems.session';
const origin = (import.meta.env.VITE_EMS_API_URL || 'http://localhost:8080').replace(/\/+$/, '');
export const toasts = writable(null);
let toastTimer;

export function readSession() {
	try {
		const session = JSON.parse(sessionStorage.getItem(sessionKey));
		if (
			session?.token &&
			['ADMIN', 'MANAGER'].includes(session.role) &&
			Date.parse(session.expiresAt) > Date.now()
		)
			return session;
		sessionStorage.removeItem(sessionKey);
	} catch {
		return null;
	}
	return null;
}

export function saveSession(session) {
	sessionStorage.setItem(sessionKey, JSON.stringify(session));
}

export function homeFor(role) {
	return role === 'ADMIN' ? '/admin' : '/manager';
}

export function signOut() {
	sessionStorage.removeItem(sessionKey);
	return goto('/auth/login', { replace: true });
}

export function notify(message, kind = 'success') {
	clearTimeout(toastTimer);
	toasts.set({ message, kind });
	toastTimer = setTimeout(() => toasts.set(null), 4500);
}

export async function api(path, { method = 'GET', body, signal, response } = {}) {
	const session = path === '/auth/login' ? null : readSession();
	if (!session && path !== '/auth/login') {
		void signOut();
		throw new Error('Sign in again to continue.');
	}
	const headers = {};
	if (session) headers.Authorization = 'Bearer ' + session.token;
	const multipart = body instanceof FormData;
	if (body !== undefined && !multipart) headers['Content-Type'] = 'application/json';

	let result;
	try {
		result = await fetch(origin + '/api' + path, {
			method,
			headers,
			signal,
			body: multipart || body === undefined ? body : JSON.stringify(body)
		});
	} catch (error) {
		if (signal?.aborted) throw error;
		throw new Error('Could not reach the EMS API. Check that the API is running and retry.');
	}
	if (!result.ok) {
		const details = await result.json().catch(() => null);
		if (result.status === 401 && session) {
			const current = readSession();
			if (!current || current.token === session.token) {
				notify('Your session ended. Sign in again.', 'error');
				void signOut();
			}
		}
		const message =
			result.status === 403
				? 'You do not have permission to do that.'
				: details?.message || 'The request failed. Try again.';
		throw Object.assign(new Error(message), {
			status: result.status,
			fieldErrors: details?.fieldErrors || {}
		});
	}
	if (result.status === 204) return null;
	return response === 'blob' ? result.blob() : result.json();
}
