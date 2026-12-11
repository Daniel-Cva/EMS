<script>
	import { goto } from '$app/navigation';
	import ArrowLeft from '@lucide/svelte/icons/arrow-left';
	import BriefcaseBusiness from '@lucide/svelte/icons/briefcase-business';
	import FileText from '@lucide/svelte/icons/file-text';
	import ClockArrowLeft from '@lucide/svelte/icons/clock-arrow-left';
	import Pencil from '@lucide/svelte/icons/pencil';
	import Trash from '@lucide/svelte/icons/trash';
	import UserRound from '@lucide/svelte/icons/user-round';
	import Wallet from '@lucide/svelte/icons/wallet';
	import { api, notify } from '#lib/api.js';
	import { date, label } from '#lib/format.js';
	import DocumentPane from './DocumentPane.svelte';
	import PayrollPane from './PayrollPane.svelte';
	import RecordDialog from './RecordDialog.svelte';
	import SalaryPane from './SalaryPane.svelte';

	let { id, base, admin } = $props();
	const tabs = [
		{ key: 'overview', title: 'Overview', icon: BriefcaseBusiness },
		{ key: 'personal', title: 'Personal', icon: UserRound },
		{ key: 'payroll', title: 'Payroll', icon: Wallet },
		{ key: 'documents', title: 'Documents', icon: FileText },
		{ key: 'salary', title: 'Salary history', icon: ClockArrowLeft }
	];

	let employee = $state.raw(null);
	let departments = $state.raw([]);
	let active = $state('overview');
	let loading = $state(true);
	let problem = $state('');
	let attempt = $state(0);
	let confirmDelete = $state(false);
	let deleting = $state(false);
	let deleteProblem = $state('');
	const department = $derived(departments.find((item) => item.id === employee?.departmentId));

	async function load(employeeId, signal) {
		loading = true;
		problem = '';
		try {
			const [record, departmentList] = await Promise.all([
				api(`/employees/${employeeId}`, { signal }),
				api('/departments', { signal })
			]);
			if (signal.aborted) return;
			employee = record;
			departments = departmentList;
		} catch (error) {
			if (!signal.aborted) problem = error.message;
		} finally {
			if (!signal.aborted) loading = false;
		}
	}

	$effect(() => {
		attempt;
		const controller = new AbortController();
		void load(id, controller.signal);
		return () => controller.abort();
	});

	async function removeEmployee() {
		deleting = true;
		deleteProblem = '';
		try {
			await api(`/employees/${id}`, { method: 'DELETE' });
			notify(`${employee.firstName} ${employee.lastName} was removed.`);
			await goto(`${base}/employees`);
		} catch (error) {
			deleteProblem = error.message;
		} finally {
			deleting = false;
		}
	}
</script>

<svelte:head>
	<title>{employee ? `${employee.firstName} ${employee.lastName}` : 'Employee'} | PeopleOps</title>
</svelte:head>

{#snippet facts(heading, fields)}
	<section class="card px-5 py-5 sm:px-6">
		<h2 class="mb-4 text-base font-semibold tracking-tight">{heading}</h2>
		<dl class="grid gap-x-8 gap-y-5 sm:grid-cols-2 lg:grid-cols-3">
			{#each fields as [name, value] (name)}
				<div class="min-w-0">
					<dt class="text-xs font-medium text-[#675d77]">{name}</dt>
					<dd class="mt-1 text-sm font-medium break-words">{value || '—'}</dd>
				</div>
			{/each}
		</dl>
	</section>
{/snippet}

<a
	href={`${base}/employees`}
	class="mb-5 inline-flex items-center gap-2 rounded-sm text-sm font-semibold text-[#5d43c3] hover:text-[#3e2b93]"
>
	<ArrowLeft size={16} aria-hidden="true" /> Back to employees
</a>

{#if loading}
	<div class="card px-6 py-8 text-sm text-[#675d77]" role="status">Loading employee…</div>
{:else if problem}
	<div class="notice flex flex-wrap items-center justify-between gap-3" role="alert">
		<span>{problem}</span>
		<button type="button" class="btn btn-secondary" onclick={() => attempt++}>Retry</button>
	</div>
{:else if employee}
	<section class="card overflow-hidden">
		<div class="flex flex-wrap items-center justify-between gap-5 px-5 py-6 sm:px-7">
			<div class="flex min-w-0 items-center gap-4">
				<div
					class="grid size-15 shrink-0 place-items-center rounded-2xl bg-[#ede7ff] text-xl font-semibold text-[#6043cf]"
					aria-hidden="true"
				>
					{employee.firstName[0]}{employee.lastName[0]}
				</div>
				<div class="min-w-0">
					<div class="flex flex-wrap items-center gap-2">
						<h1 class="text-2xl font-semibold tracking-tight break-words sm:text-[1.9rem]">
							{employee.firstName}
							{employee.lastName}
						</h1>
						<span
							class={['badge', employee.status === 'ACTIVE' && '!bg-[#ebf7ef] !text-[#28633b]']}
						>
							{label(employee.status)}
						</span>
					</div>
					<p class="mt-1 text-sm text-[#675d77]">
						{employee.designation}{department ? ` · ${department.name}` : ''}
					</p>
				</div>
			</div>
			<div class="flex flex-wrap items-center gap-2">
				<a href={`${base}/employees/${id}/edit`} class="btn btn-secondary">
					<Pencil size={15} aria-hidden="true" /> Edit employee
				</a>
				{#if admin}
					<button
						type="button"
						class="btn btn-danger"
						onclick={() => {
							deleteProblem = '';
							confirmDelete = true;
						}}
					>
						<Trash size={15} aria-hidden="true" /> Delete employee
					</button>
				{/if}
			</div>
		</div>
		<div class="border-t border-[#eeebf5] px-4 sm:px-7">
			<div class="flex gap-4 overflow-x-auto sm:gap-6" aria-label="Employee sections" role="group">
				{#each tabs as tab (tab.key)}
					<button
						type="button"
						aria-pressed={active === tab.key}
						onclick={() => (active = tab.key)}
						class="flex shrink-0 items-center gap-2 border-b-2 border-transparent px-1 py-4 text-sm font-medium whitespace-nowrap text-[#675d77] hover:text-[#5139bf] aria-pressed:border-[#6145dc] aria-pressed:text-[#5139bf]"
					>
						<tab.icon size={16} aria-hidden="true" />
						{tab.title}
					</button>
				{/each}
			</div>
		</div>
	</section>

	<div class="mt-5 space-y-4">
		{#if active === 'overview'}
			{@render facts('Employment', [
				['Employee code', employee.employeeCode],
				['Work email', employee.workEmail],
				['Department', department?.name],
				['Employment type', label(employee.employmentType)],
				['Work location', employee.workLocation],
				['Joined', date(employee.dateOfJoining)],
				['Exit date', date(employee.dateOfExit)]
			])}
			{#if employee.reportingManagerId}
				<section class="card px-5 py-5 sm:px-6">
					<h2 class="mb-2 text-base font-semibold tracking-tight">Reporting manager</h2>
					<a
						href={`${base}/employees/${employee.reportingManagerId}`}
						class="text-sm font-semibold text-[#5d43c3]"
					>
						Open manager record
					</a>
				</section>
			{/if}
		{:else if active === 'personal'}
			{@render facts('Personal details', [
				['Date of birth', date(employee.dateOfBirth)],
				['Gender', label(employee.gender)],
				['Marital status', label(employee.maritalStatus)],
				['Phone', employee.phone],
				['Personal email', employee.personalEmail],
				['Current address', employee.currentAddress],
				['Permanent address', employee.permanentAddress]
			])}
			{@render facts('Emergency contact', [
				['Name', employee.emergencyContactName],
				['Phone', employee.emergencyContactPhone],
				['Relationship', employee.emergencyContactRelation]
			])}
		{:else if active === 'payroll'}
			{@render facts('Bank and tax information', [
				['Bank', employee.bankName],
				['Account number', employee.bankAccountNumber],
				['IFSC', employee.bankIfsc],
				['PAN', employee.panNumber],
				['UAN', employee.uanNumber]
			])}
			<PayrollPane {id} />
		{:else if active === 'documents'}
			<DocumentPane {id} {admin} />
		{:else}
			<SalaryPane {id} />
		{/if}
	</div>

	{#if confirmDelete}
		<RecordDialog title="Delete employee" busy={deleting} close={() => (confirmDelete = false)}>
			<p class="text-sm leading-6 text-[#675d77]">
				Remove {employee.firstName}
				{employee.lastName} from the employee directory?
			</p>
			{#if deleteProblem}<p class="notice mt-3" role="alert">{deleteProblem}</p>{/if}
			<div class="mt-6 flex justify-end gap-2">
				<button
					type="button"
					class="btn btn-secondary"
					disabled={deleting}
					onclick={() => (confirmDelete = false)}
				>
					Cancel
				</button>
				<button type="button" class="btn btn-danger" disabled={deleting} onclick={removeEmployee}>
					{deleting ? 'Deleting…' : 'Delete employee'}
				</button>
			</div>
		</RecordDialog>
	{/if}
{/if}
