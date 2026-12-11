<script>
	import ClipboardList from '@lucide/svelte/icons/clipboard-list';
	import ClockArrowLeft from '@lucide/svelte/icons/clock-arrow-left';
	import KeyRound from '@lucide/svelte/icons/key-round';
	import UserRoundCog from '@lucide/svelte/icons/user-round-cog';
	import UserRoundPlus from '@lucide/svelte/icons/user-round-plus';
	import X from '@lucide/svelte/icons/x';
	import { api, notify } from '#lib/api.js';
	import { dateTime, label } from '#lib/format.js';
	import Pager from '#lib/Pager.svelte';

	let { kind } = $props();
	const screens = {
		users: {
			title: 'User accounts',
			description: 'Create manager accounts and manage workspace access.',
			icon: UserRoundCog
		},
		'audit-logs': {
			title: 'Audit logs',
			description: 'Review changes to records, payroll, and workspace access.',
			icon: ClipboardList
		},
		'login-logs': {
			title: 'Login logs',
			description: 'Review successful and rejected sign-in attempts.',
			icon: ClockArrowLeft
		}
	};
	let screen = $derived(screens[kind]);
	let result = $state.raw(null);
	let busy = $state(true);
	let error = $state('');
	let page = $state(0);
	let filter = $state('');
	let filter2 = $state('');
	let refresh = $state(0);
	let modal = $state();
	let mode = $state('create');
	let target = $state.raw(null);
	let values = $state({});
	let actionError = $state('');
	let saving = $state(false);

	$effect(() => {
		const params = new URLSearchParams({ page, size: 15 });
		const type = kind;
		if (type === 'audit-logs') {
			if (filter) params.set('entityType', filter);
			if (filter2.trim()) params.set('performedBy', filter2.trim());
		}
		if (type === 'login-logs') {
			if (filter.trim()) params.set('username', filter.trim());
			if (filter2) params.set('success', filter2);
		}
		void refresh;
		const controller = new AbortController();
		busy = true;
		error = '';
		const timer = setTimeout(
			async () => {
				try {
					const records = await api('/admin/' + type + '?' + params, { signal: controller.signal });
					if (records.totalPages && records.page >= records.totalPages)
						page = records.totalPages - 1;
					else result = records;
				} catch (cause) {
					if (!controller.signal.aborted) error = cause.message;
				} finally {
					if (!controller.signal.aborted) busy = false;
				}
			},
			filter || filter2 ? 200 : 0
		);
		return () => {
			clearTimeout(timer);
			controller.abort();
		};
	});

	function open(action, account = null) {
		mode = action;
		target = account;
		actionError = '';
		values = {};
		modal.showModal();
	}

	async function submit(event) {
		event.preventDefault();
		if (saving) return;
		actionError = '';
		if (values.password && new TextEncoder().encode(values.password).length > 72) {
			actionError = 'Password may contain at most 72 UTF-8 bytes.';
			return;
		}
		saving = true;
		try {
			if (mode === 'create') {
				await api('/admin/users', {
					method: 'POST',
					body: {
						username: values.username.trim(),
						fullName: values.fullName.trim(),
						email: values.email.trim(),
						password: values.password,
						role: 'MANAGER'
					}
				});
				notify('Manager account created.');
			} else if (mode === 'reset') {
				await api('/admin/users/' + target.id + '/password-reset', {
					method: 'PATCH',
					body: { password: values.password }
				});
				notify('Manager password reset.');
			} else {
				await api('/admin/users/' + target.id + '/enabled', {
					method: 'PATCH',
					body: { enabled: !target.enabled }
				});
				notify(target.enabled ? 'Manager access disabled.' : 'Manager access restored.');
			}
			modal.close();
			refresh++;
		} catch (cause) {
			actionError = Object.values(cause.fieldErrors || {}).join(' · ') || cause.message;
		} finally {
			saving = false;
		}
	}
</script>

<svelte:head><title>{screen.title} | PeopleOps</title></svelte:head>

<div class="page-heading">
	<div>
		<h1>{screen.title}</h1>
		<p class="muted mt-2">{screen.description}</p>
	</div>
	{#if kind === 'users'}<button
			class="btn btn-primary"
			type="button"
			onclick={() => open('create')}
		>
			<UserRoundPlus size={18} /> Add manager
		</button>{/if}
</div>

<section class="card mt-6 overflow-hidden" aria-label={screen.title}>
	{#if kind === 'audit-logs'}
		<div class="flex flex-wrap gap-3 border-b border-slate-100 p-4">
			<select
				class="field max-w-52"
				aria-label="Filter by record type"
				bind:value={filter}
				onchange={() => (page = 0)}
			>
				<option value="">All record types</option>
				{#each ['EMPLOYEE', 'APP_USER', 'SALARY', 'PAYSLIP', 'DOCUMENT'] as type (type)}<option
						value={type}
					>
						{label(type)}
					</option>{/each}
			</select>
			<input
				class="field max-w-60"
				type="search"
				placeholder="Performed by"
				aria-label="Filter by actor"
				maxlength="50"
				bind:value={filter2}
				oninput={() => (page = 0)}
			/>
		</div>
	{:else if kind === 'login-logs'}
		<div class="flex flex-wrap gap-3 border-b border-slate-100 p-4">
			<input
				class="field max-w-60"
				type="search"
				placeholder="Exact username"
				aria-label="Filter by username"
				maxlength="50"
				bind:value={filter}
				oninput={() => (page = 0)}
			/>
			<select
				class="field max-w-48"
				aria-label="Filter by sign-in result"
				bind:value={filter2}
				onchange={() => (page = 0)}
			>
				<option value="">All results</option><option value="true">Successful</option><option
					value="false"
				>
					Rejected
				</option>
			</select>
		</div>
	{/if}

	{#if error}
		<div class="m-4 flex flex-wrap items-center gap-3">
			<p class="notice notice-error" role="alert">{error}</p>
			<button type="button" class="btn btn-secondary" onclick={() => refresh++}>Retry</button>
		</div>
	{:else if busy && !result}
		<div class="p-4" role="status" aria-label={'Loading ' + screen.title.toLowerCase()}>
			<div class="skeleton"></div>
		</div>
	{:else if result?.content.length}
		<div class="overflow-x-auto" aria-busy={busy}>
			<table class="table min-w-[650px]">
				<thead>
					{#if kind === 'users'}<tr>
							<th scope="col">Account</th><th scope="col">Role</th><th scope="col">Access</th><th
								scope="col"
							>
								Last sign-in
							</th><th scope="col">Actions</th>
						</tr>
					{:else if kind === 'audit-logs'}<tr>
							<th scope="col">Action</th><th scope="col">Record</th><th scope="col">
								Performed by
							</th><th scope="col">Changed fields</th><th scope="col">Date</th>
						</tr>
					{:else}<tr>
							<th scope="col">Username</th><th scope="col">Result</th><th scope="col">Reason</th><th
								scope="col"
							>
								IP address
							</th><th scope="col">Date</th>
						</tr>{/if}
				</thead>
				<tbody>
					{#each result.content as row (row.id)}
						<tr>
							{#if kind === 'users'}
								<td>
									<strong>{row.fullName}</strong>
									<div class="muted mt-0.5 text-xs">{row.username} · {row.email}</div>
								</td>
								<td><span class="badge badge-iris">{label(row.role)}</span></td>
								<td>
									<span class={['badge', row.enabled ? 'badge-good' : 'badge-bad']}>
										{row.enabled ? 'Enabled' : 'Disabled'}
									</span>
								</td>
								<td>{dateTime(row.lastLoginAt)}</td>
								<td>
									{#if row.role === 'MANAGER'}<div class="flex flex-wrap gap-2">
											<button
												type="button"
												class="btn btn-secondary"
												onclick={() => open('toggle', row)}
											>
												{row.enabled ? 'Disable' : 'Enable'}
											</button>
											<button
												type="button"
												class="icon-button"
												aria-label={'Reset password for ' + row.username}
												title="Reset password"
												onclick={() => open('reset', row)}
											>
												<KeyRound size={17} />
											</button>
										</div>{:else}—{/if}
								</td>
							{:else if kind === 'audit-logs'}
								<td class="font-bold">{label(row.action)}</td><td>
									{label(row.entityType)}{row.entityId ? ' #' + row.entityId : ''}
								</td>
								<td>{row.performedBy}</td><td class="max-w-80 text-xs">
									{row.details?.changedFields?.join(', ') || '—'}
								</td>
								<td class="whitespace-nowrap">{dateTime(row.performedAt)}</td>
							{:else}
								<td class="font-bold">{row.username}</td><td>
									<span class={['badge', row.success ? 'badge-good' : 'badge-bad']}>
										{row.success ? 'Successful' : 'Rejected'}
									</span>
								</td>
								<td>{label(row.failureReason)}</td><td>{row.ipAddress || '—'}</td><td
									class="whitespace-nowrap"
								>
									{dateTime(row.loggedAt)}
								</td>
							{/if}
						</tr>
					{/each}
				</tbody>
			</table>
		</div>
		<Pager {result} change={(value) => (page = value)} />
	{:else}
		<div class="empty">
			<screen.icon size={28} />
			<h3>No records found</h3>
			<p>
				{filter || filter2
					? 'Try adjusting the filters.'
					: 'Records will appear here as activity is recorded.'}
			</p>
		</div>
	{/if}
</section>

{#if kind === 'users'}
	<dialog
		class="dialog"
		bind:this={modal}
		aria-labelledby="account-dialog-title"
		oncancel={(event) => {
			if (saving) event.preventDefault();
		}}
	>
		<div class="mb-5 flex items-center justify-between gap-3">
			<h2 id="account-dialog-title">
				{mode === 'create'
					? 'Add manager'
					: mode === 'reset'
						? 'Reset password'
						: target?.enabled
							? 'Disable manager access'
							: 'Enable manager access'}
			</h2>
			<button
				type="button"
				class="icon-button"
				aria-label="Close dialog"
				disabled={saving}
				onclick={() => modal.close()}
			>
				<X size={18} />
			</button>
		</div>
		<form onsubmit={submit} class="grid gap-4">
			{#if mode === 'create'}
				<label class="label">
					Full name<input class="field" required maxlength="100" bind:value={values.fullName} />
				</label>
				<label class="label">
					Username<input
						class="field"
						required
						maxlength="50"
						pattern={'[A-Za-z0-9._\\-]{1,50}'}
						bind:value={values.username}
						autocomplete="off"
					/>
				</label>
				<label class="label">
					Email<input
						class="field"
						type="email"
						required
						maxlength="120"
						bind:value={values.email}
					/>
				</label>
			{/if}
			{#if mode === 'reset'}
				<p class="muted">
					Set a new password for {target.username}. Their current sessions will end.
				</p>
			{/if}
			{#if mode === 'create' || mode === 'reset'}
				<label class="label">
					{mode === 'reset' ? 'New password' : 'Password'}<input
						class="field"
						type="password"
						required
						maxlength="72"
						bind:value={values.password}
						autocomplete="new-password"
					/>
				</label>
			{:else}
				<p class="muted">
					{target.enabled
						? 'End active sessions and prevent sign-in for '
						: 'Restore sign-in access for '}{target.username}.
				</p>
			{/if}
			{#if actionError}<p class="notice notice-error" role="alert">{actionError}</p>{/if}
			<div class="flex flex-wrap justify-end gap-2">
				<button
					type="button"
					class="btn btn-secondary"
					disabled={saving}
					onclick={() => modal.close()}
				>
					Cancel
				</button>
				<button
					class={['btn', mode === 'toggle' && target?.enabled ? 'btn-danger' : 'btn-primary']}
					disabled={saving}
				>
					{saving
						? 'Saving…'
						: mode === 'create'
							? 'Create manager'
							: mode === 'reset'
								? 'Reset password'
								: target.enabled
									? 'Disable account'
									: 'Enable account'}
				</button>
			</div>
		</form>
	</dialog>
{/if}
