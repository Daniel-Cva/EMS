<script>
	import CirclePlus from '@lucide/svelte/icons/circle-plus';
	import ClockArrowLeft from '@lucide/svelte/icons/clock-arrow-left';
	import { api, notify } from '#lib/api.js';
	import { date, label, money } from '#lib/format.js';
	import RecordDialog from './RecordDialog.svelte';

	let { id } = $props();
	let history = $state.raw(null);
	let loading = $state(true);
	let problem = $state('');
	let retry = $state(0);
	let adding = $state(false);
	let saving = $state(false);
	let formProblem = $state('');
	const reasons = ['JOINING', 'INCREMENT', 'PROMOTION', 'CORRECTION', 'OTHER'];
	const amounts = [
		['basic', 'Basic salary'],
		['hra', 'HRA'],
		['allowances', 'Allowances'],
		['deductions', 'Deductions']
	];

	async function load(employeeId, signal) {
		loading = true;
		problem = '';
		try {
			const result = await api(`/employees/${employeeId}/salary-history`, { signal });
			if (!signal.aborted) history = result;
		} catch (error) {
			if (!signal.aborted) problem = error.message;
		} finally {
			if (!signal.aborted) loading = false;
		}
	}

	$effect(() => {
		retry;
		const controller = new AbortController();
		void load(id, controller.signal);
		return () => controller.abort();
	});

	async function revise(event) {
		event.preventDefault();
		if (saving) return;
		const data = new FormData(event.currentTarget);
		const body = Object.fromEntries(
			[...data].map(([key, value]) => [key, value === '' ? null : value])
		);
		saving = true;
		formProblem = '';
		try {
			await api(`/employees/${id}/salary-history`, { method: 'POST', body });
			adding = false;
			retry++;
			notify('Salary revision added.');
		} catch (error) {
			formProblem = error.message;
		} finally {
			saving = false;
		}
	}
</script>

<section class="card overflow-hidden">
	<div class="flex flex-wrap items-center justify-between gap-3 px-5 py-5 sm:px-6">
		<div>
			<h2 class="text-base font-semibold tracking-tight">Salary history</h2>
			<p class="mt-1 text-sm text-[#675d77]">Review effective pay and record revisions.</p>
		</div>
		<button
			type="button"
			class="btn btn-primary"
			onclick={() => {
				formProblem = '';
				adding = true;
			}}
		>
			<CirclePlus size={16} aria-hidden="true" /> Add revision
		</button>
	</div>

	{#if loading}
		<p class="border-t border-[#eeebf5] px-6 py-6 text-sm text-[#675d77]" role="status">
			Loading salary history…
		</p>
	{:else if problem}
		<div class="notice m-4 flex flex-wrap items-center justify-between gap-3" role="alert">
			<span>{problem}</span><button type="button" class="btn btn-secondary" onclick={() => retry++}>
				Retry
			</button>
		</div>
	{:else if !history?.history.length}
		<div class="empty border-t border-[#eeebf5] px-6 py-8 text-center">
			<ClockArrowLeft size={23} class="mx-auto mb-3 text-[#6145dc]" aria-hidden="true" />
			<p class="text-sm font-semibold">No salary revisions</p>
			<p class="mt-1 text-sm text-[#675d77]">Add a revision to start the salary record.</p>
		</div>
	{:else}
		{#if history.current}
			<div
				class="mx-5 mb-5 flex flex-wrap items-center gap-x-8 gap-y-3 rounded-xl border border-[#e8defb] bg-[#f7f3ff] px-4 py-4 sm:mx-6"
			>
				<div>
					<p class="text-xs font-medium text-[#675d77]">Current net pay</p>
					<p class="mt-1 text-xl font-semibold tracking-tight text-[#3e2b86]">
						{money(history.current.net)}
					</p>
				</div>
				<div>
					<p class="text-xs font-medium text-[#675d77]">Effective from</p>
					<p class="mt-1 text-sm font-semibold">{date(history.current.effectiveFrom)}</p>
				</div>
				<div>
					<p class="text-xs font-medium text-[#675d77]">Gross pay</p>
					<p class="mt-1 text-sm font-semibold">{money(history.current.gross)}</p>
				</div>
			</div>
		{/if}
		<div class="overflow-x-auto border-t border-[#eeebf5]">
			<table class="table w-full min-w-[640px] text-sm">
				<thead>
					<tr>
						<th scope="col">Effective from</th><th scope="col">Reason</th><th scope="col">
							Basic
						</th><th scope="col">Gross</th><th scope="col">Deductions</th><th scope="col">
							Net pay
						</th>
					</tr>
				</thead>
				<tbody>
					{#each history.history as item (item.id)}
						<tr>
							<td>{date(item.effectiveFrom)}</td>
							<td>
								{label(item.reason)}{#if item.remarks}<p
										class="mt-0.5 max-w-40 text-xs break-words text-[#675d77]"
									>
										{item.remarks}
									</p>{/if}
							</td>
							<td>{money(item.basic)}</td>
							<td>{money(item.gross)}</td>
							<td>{money(item.deductions)}</td>
							<td class="font-semibold">{money(item.net)}</td>
						</tr>
					{/each}
				</tbody>
			</table>
		</div>
	{/if}
</section>

{#if adding}
	<RecordDialog title="Add salary revision" busy={saving} close={() => (adding = false)}>
		<form onsubmit={revise} class="space-y-4">
			<fieldset disabled={saving} class="grid gap-3 sm:grid-cols-2">
				<label class="label">
					Effective from <input class="field" name="effectiveFrom" type="date" required />
				</label>
				<label class="label">
					Reason
					<select class="field" name="reason" required>
						<option value="">Choose a reason</option>
						{#each reasons as reason (reason)}<option value={reason}>{label(reason)}</option>{/each}
					</select>
				</label>
				{#each amounts as [key, title] (key)}
					<label class="label">
						{title}
						<input
							class="field"
							name={key}
							type="number"
							min="0"
							max="9999999999.99"
							step="0.01"
							placeholder="0.00"
							required={key === 'basic'}
						/>
					</label>
				{/each}
				<label class="label sm:col-span-2">
					Remarks <textarea class="field" name="remarks" rows="2" maxlength="255"></textarea>
				</label>
			</fieldset>
			{#if formProblem}<p class="notice" role="alert">{formProblem}</p>{/if}
			<div class="flex justify-end gap-2">
				<button
					type="button"
					class="btn btn-secondary"
					disabled={saving}
					onclick={() => (adding = false)}
				>
					Cancel
				</button>
				<button type="submit" class="btn btn-primary" disabled={saving}>
					{saving ? 'Saving…' : 'Save revision'}
				</button>
			</div>
		</form>
	</RecordDialog>
{/if}
