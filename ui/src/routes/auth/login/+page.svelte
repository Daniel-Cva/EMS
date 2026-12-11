<script>
	import { goto } from '$app/navigation';
	import ArrowRight from '@lucide/svelte/icons/arrow-right';
	import BuildingComplex from '@lucide/svelte/icons/building-complex';
	import Eye from '@lucide/svelte/icons/eye';
	import EyeOff from '@lucide/svelte/icons/eye-off';
	import FingerprintPattern from '@lucide/svelte/icons/fingerprint-pattern';
	import FolderCheck from '@lucide/svelte/icons/folder-check';
	import UsersRound from '@lucide/svelte/icons/users-round';
	import Workflow from '@lucide/svelte/icons/workflow';
	import { api, homeFor, saveSession } from '#lib/api.js';

	let username = $state('');
	let password = $state('');
	let showPassword = $state(false);
	let pending = $state(false);
	let error = $state('');

	async function submit(event) {
		event.preventDefault();
		if (pending) return;
		pending = true;
		error = '';
		try {
			const session = await api('/auth/login', {
				method: 'POST',
				body: { username: username.trim(), password }
			});
			saveSession(session);
			await goto(homeFor(session.role), { replace: true });
		} catch (cause) {
			error = cause.message;
		} finally {
			pending = false;
		}
	}
</script>

<svelte:head>
	<title>Sign in | PeopleOps</title><meta
		name="description"
		content="Sign in to the employee management workspace."
	/>
</svelte:head>

<main class="login-shell">
	<section class="login-scene" aria-label="PeopleOps employee management">
		<div class="brand brand-light">
			<span class="brand-icon"><Workflow size={21} /></span> PeopleOps
		</div>
		<div class="scene-copy">
			<h2>People operations<br />in one place</h2>
			<p>Find employee records, manage payroll, and keep documents organized.</p>
		</div>
		<div class="scene-art" aria-hidden="true">
			<div class="orbit orbit-outer"></div>
			<div class="orbit orbit-middle"></div>
			<div class="orbit orbit-inner"></div>
			<span class="orbit-dot dot-one"></span><span class="orbit-dot dot-two"></span><span
				class="orbit-dot dot-three"
			></span>
			<span class="orbit-tile tile-main"><UsersRound size={42} strokeWidth={1.55} /></span>
			<span class="orbit-tile tile-org"><BuildingComplex size={23} strokeWidth={1.6} /></span>
			<span class="orbit-tile tile-files"><FolderCheck size={23} strokeWidth={1.6} /></span>
			<span class="orbit-tile tile-security">
				<FingerprintPattern size={23} strokeWidth={1.6} />
			</span>
		</div>
		<div class="scene-footer"><span></span> Employee management system</div>
	</section>
	<section class="login-content">
		<div class="login-form">
			<div class="brand mobile-brand">
				<span class="brand-icon"><Workflow size={21} /></span> PeopleOps
			</div>
			<h1>Sign in</h1>
			<p class="muted mt-2 mb-8">Enter your workspace credentials to continue.</p>
			<form onsubmit={submit} class="grid gap-5">
				<label class="label">
					Username
					<input
						class="field"
						name="username"
						bind:value={username}
						required
						maxlength="50"
						autocomplete="username"
						placeholder="Enter your username"
					/>
				</label>
				<div class="grid gap-2">
					<label class="label" for="password">Password</label>
					<div class="password-field">
						<input
							class="field"
							id="password"
							name="password"
							type={showPassword ? 'text' : 'password'}
							bind:value={password}
							required
							maxlength="72"
							autocomplete="current-password"
							placeholder="Enter your password"
						/>
						<button
							type="button"
							class="icon-button"
							aria-label={showPassword ? 'Hide password' : 'Show password'}
							onclick={() => (showPassword = !showPassword)}
						>
							{#if showPassword}<EyeOff size={18} />{:else}<Eye size={18} />{/if}
						</button>
					</div>
				</div>
				{#if error}<p class="notice notice-error" role="alert">{error}</p>{/if}
				<button class="btn btn-primary login-submit" disabled={pending}>
					{pending ? 'Signing in…' : 'Sign in'}
					{#if !pending}<ArrowRight size={17} />{/if}
				</button>
			</form>
			<p class="login-help">Need access? Contact your workspace administrator.</p>
		</div>
	</section>
</main>
