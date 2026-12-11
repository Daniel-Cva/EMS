<script>
	import ArrowUpRight from '@lucide/svelte/icons/arrow-up-right';
	import BuildingComplex from '@lucide/svelte/icons/building-complex';
	import Plus from '@lucide/svelte/icons/plus';
	import Search from '@lucide/svelte/icons/search';
	import UsersRound from '@lucide/svelte/icons/users-round';
	import { onMount } from 'svelte';
	import { api } from '#lib/api.js';
	import { date, label } from '#lib/format.js';
	import Pager from '#lib/Pager.svelte';

	let { base } = $props();
	let result = $state.raw(null);
	let departments = $state.raw([]);
	let departmentError = $state('');
	let search = $state('');
	let status = $state('');
	let departmentId = $state('');
	let sort = $state('employeeCode,asc');
	let page = $state(0);
	let refresh = $state(0);
	let busy = $state(true);
	let error = $state('');
	const statuses = ['ACTIVE', 'ON_LEAVE', 'RESIGNED', 'TERMINATED'];

	onMount(() => {
		const controller = new AbortController();
		api('/departments', { signal: controller.signal })
			.then((items) => (departments = items))
			.catch((cause) => {
				if (!controller.signal.aborted) departmentError = cause.message;
			});
		return () => controller.abort();
	});

	$effect(() => {
		const params = new URLSearchParams({ page, size: 10, sort });
		if (search.trim()) params.set('search', search.trim());
		if (status) params.set('status', status);
		if (departmentId) params.set('departmentId', departmentId);
		void refresh;
		const controller = new AbortController();
		busy = true;
		error = '';
		const timer = setTimeout(
			async () => {
				try {
					result = await api('/employees?' + params, { signal: controller.signal });
				} catch (cause) {
					if (!controller.signal.aborted) error = cause.message;
				} finally {
					if (!controller.signal.aborted) busy = false;
				}
			},
			search.trim() ? 230 : 0
		);
		return () => {
			clearTimeout(timer);
			controller.abort();
		};
	});

	function resetFilters() {
		search = '';
		status = '';
		departmentId = '';
		sort = 'employeeCode,asc';
		page = 0;
	}

	function badge(value) {
		return value === 'ACTIVE' ? 'badge-good' : value === 'ON_LEAVE' ? 'badge-warn' : '';
	}
</script>

<svelte:head><title>Employee directory | PeopleOps</title></svelte:head>

<div class="directory-hero">
	<div>
		<div class="mb-4 flex flex-wrap items-center gap-2">
			{#if result}<span class="badge badge-iris">
					<UsersRound size={14} />
					{result.totalElements}
					{result.totalElements === 1 ? 'employee' : 'employees'}{search || status || departmentId
						? ' found'
						: ''}
				</span>{/if}
			{#if departments.length}<span class="badge">
					<BuildingComplex size={14} />
					{departments.length} departments
				</span>{/if}
		</div>
		<h1>Employee directory</h1>
		<p class="muted mt-2">Find employee records and manage their details.</p>
	</div>
	<a href={base + '/employees/new'} class="btn btn-primary"><Plus size={18} /> Add employee</a>
</div>

<section class="card mt-6 overflow-hidden" aria-label="Employee results">
	<div class="directory-tools">
		<div class="search-field col-span-2 lg:col-span-1">
			<Search size={17} /><input
				class="field"
				type="search"
				aria-label="Search employees"
				placeholder="Search name, code, or work email"
				maxlength="120"
				bind:value={search}
				oninput={() => (page = 0)}
			/>
		</div>
		<select
			class="field"
			aria-label="Filter by status"
			bind:value={status}
			onchange={() => (page = 0)}
		>
			<option value="">All statuses</option>
			{#each statuses as value (value)}<option {value}>{label(value)}</option>{/each}
		</select>
		<select
			class="field"
			aria-label="Filter by department"
			bind:value={departmentId}
			onchange={() => (page = 0)}
		>
			<option value="">All departments</option>
			{#each departments as item (item.id)}<option value={String(item.id)}>
					{item.name}
				</option>{/each}
		</select>
		<select
			class="field col-span-2 lg:col-span-1"
			aria-label="Sort employees"
			bind:value={sort}
			onchange={() => (page = 0)}
		>
			<option value="employeeCode,asc">By code</option>
			<option value="firstName,asc">By name</option>
			<option value="dateOfJoining,desc">Newest hires</option>
		</select>
	</div>
	{#if departmentError}<p class="notice notice-error m-4" role="alert">{departmentError}</p>{/if}
	{#if error}
		<div class="m-4 flex flex-wrap items-center gap-3">
			<p class="notice notice-error" role="alert">{error}</p>
			<button type="button" class="btn btn-secondary" onclick={() => refresh++}>Retry</button>
		</div>
	{:else if busy && !result}
		<div class="p-4" role="status" aria-label="Loading employees"><div class="skeleton"></div></div>
	{:else if result?.content.length}
		<div class="overflow-x-auto" aria-busy={busy}>
			<table class="table md:min-w-[680px]">
				<thead>
					<tr>
						<th scope="col">Employee</th><th scope="col" class="hidden md:table-cell">
							Department
						</th><th scope="col" class="hidden md:table-cell"> Designation </th><th scope="col">
							Status
						</th><th scope="col" class="hidden md:table-cell">Joined</th><th scope="col">
							<span class="sr-only">View</span>
						</th>
					</tr>
				</thead>
				<tbody>
					{#each result.content as person (person.id)}
						<tr>
							<td>
								<div class="flex items-center gap-3">
									<span class="profile-avatar" aria-hidden="true">
										{person.firstName[0]}{person.lastName[0]}
									</span>
									<div class="min-w-0 wrap-anywhere">
										<a
											class="font-extrabold hover:text-iris"
											href={base + '/employees/' + person.id}
										>
											{person.firstName}
											{person.lastName}
										</a>
										<div class="muted mt-0.5 text-xs">{person.employeeCode}</div>
									</div>
								</div>
							</td>
							<td class="hidden md:table-cell">{person.departmentName || '—'}</td><td
								class="hidden md:table-cell"
							>
								{person.designation}
							</td>
							<td><span class={['badge', badge(person.status)]}>{label(person.status)}</span></td>
							<td class="hidden whitespace-nowrap md:table-cell">{date(person.dateOfJoining)}</td>
							<td>
								<a
									class="icon-button"
									href={base + '/employees/' + person.id}
									aria-label={'View ' + person.firstName + ' ' + person.lastName}
								>
									<ArrowUpRight size={17} />
								</a>
							</td>
						</tr>
					{/each}
				</tbody>
			</table>
		</div>
		<Pager {result} change={(value) => (page = value)} />
	{:else}
		<div class="empty">
			<UsersRound size={28} />
			{#if search || status || departmentId}
				<h3>No matching employees</h3>
				<p>Try another search or clear your filters.</p>
				<button type="button" class="btn btn-secondary mt-2" onclick={resetFilters}>
					Clear filters
				</button>
			{:else}
				<h3>No employees yet</h3>
				<p>Add your first employee to get started.</p>
				<a href={base + '/employees/new'} class="btn btn-secondary mt-2">Add employee</a>
			{/if}
		</div>
	{/if}
</section>
