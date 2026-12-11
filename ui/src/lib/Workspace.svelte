<script>
	import { page } from '$app/state';
	import ClipboardList from '@lucide/svelte/icons/clipboard-list';
	import ClockArrowLeft from '@lucide/svelte/icons/clock-arrow-left';
	import LogOut from '@lucide/svelte/icons/log-out';
	import UsersRound from '@lucide/svelte/icons/users-round';
	import UserRoundCog from '@lucide/svelte/icons/user-round-cog';
	import Workflow from '@lucide/svelte/icons/workflow';
	import { signOut } from '#lib/api.js';

	let { children, session, base } = $props();
	const adminLinks = [
		{ path: '/users', label: 'User accounts', icon: UserRoundCog },
		{ path: '/audit-logs', label: 'Audit logs', icon: ClipboardList },
		{ path: '/login-logs', label: 'Login logs', icon: ClockArrowLeft }
	];
	let pathname = $derived(page.url.pathname);
	let directory = $derived(pathname === base || pathname.startsWith(base + '/employees'));
	let title = $derived(
		directory
			? 'Employee directory'
			: adminLinks.find((item) => pathname === base + item.path)?.label
	);
	let initials = $derived(session?.username?.slice(0, 2).toUpperCase());

	$effect(() => {
		const timeout = setTimeout(
			() => void signOut(),
			Math.max(0, Date.parse(session.expiresAt) - Date.now())
		);
		return () => clearTimeout(timeout);
	});
</script>

<div class="workspace">
	<a class="skip-link" href="#workspace-main">Skip to content</a>
	<aside class="sidebar">
		<a class="brand" href={base}>
			<span class="brand-icon"><Workflow size={21} /></span> PeopleOps
		</a>
		<nav aria-label="Workspace navigation">
			<p class="nav-section">Workspace</p>
			<a href={base} class:active={directory} aria-current={directory ? 'page' : undefined}>
				<UsersRound size={18} /> <span>Employees</span>
			</a>
			{#if session.role === 'ADMIN'}
				<p class="nav-section">Administration</p>
				{#each adminLinks as link (link.path)}
					<a
						href={base + link.path}
						class:active={pathname === base + link.path}
						aria-current={pathname === base + link.path ? 'page' : undefined}
					>
						<link.icon size={18} /> <span>{link.label}</span>
					</a>
				{/each}
			{/if}
		</nav>
		<div class="workspace-account">
			<span class="profile-avatar">{initials}</span>
			<div class="min-w-0 flex-1">
				<strong>{session.username}</strong><small>
					{session.role === 'ADMIN' ? 'Administrator' : 'Manager'}
				</small>
			</div>
			<button
				class="icon-button"
				type="button"
				aria-label="Sign out"
				title="Sign out"
				onclick={signOut}
			>
				<LogOut size={17} />
			</button>
		</div>
	</aside>
	<div class="workspace-body">
		<header class="topbar">
			<span class="topbar-path">
				Workspace <span aria-hidden="true">/</span> <strong>{title}</strong>
			</span>
			<span class="badge badge-iris">{session.role === 'ADMIN' ? 'Admin' : 'Manager'}</span>
		</header>
		<main class="workspace-main" id="workspace-main">{@render children()}</main>
	</div>
</div>
