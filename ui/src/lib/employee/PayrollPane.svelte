<script>
	import CirclePlus from '@lucide/svelte/icons/circle-plus';
	import Pencil from '@lucide/svelte/icons/pencil';
	import ReceiptText from '@lucide/svelte/icons/receipt-text';
	import { api, notify } from '#lib/api.js';
	import { date, label, money } from '#lib/format.js';
	import RecordDialog from './RecordDialog.svelte';

	let { id } = $props();
	let payslips = $state.raw([]);
	let loading = $state(true);
	let problem = $state('');
	let retry = $state(0);
	let generating = $state(false);
	let editing = $state.raw(null);
	let status = $state('PENDING');
	let saving = $state(false);
	let formProblem = $state('');
	const months = [
		'January',
		'February',
		'March',
		'April',
		'May',
		'June',
		'July',
		'August',
		'September',
		'October',
		'November',
		'December'
	];
	const statuses = ['PENDING', 'PAID', 'ON_HOLD'];
	const today = new Date();
	const todayIso = today.toISOString().slice(0, 10);

	async function load(employeeId, signal) {
		loading = true;
		problem = '';
		try {
			const result = await api(`/employees/${employeeId}/payslips`, { signal });
			if (!signal.aborted) payslips = result;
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

	async function save(event) {
		event.preventDefault();
		if (saving) return;
		const form = new FormData(event.currentTarget);
		const target = editing;
		saving = true;
		formProblem = '';
		try {
			if (target) {
				const paidOn = status === 'PAID' ? form.get('paidOn') || null : null;
				await api(`/payslips/${target.id}/status`, { method: 'PATCH', body: { status, paidOn } });
			} else {
				await api(`/employees/${id}/payslips`, {
					method: 'POST',
					body: { year: Number(form.get('year')), month: Number(form.get('month')) }
				});
			}
			close();
			retry++;
			notify(target ? 'Payslip updated.' : 'Payslip generated.');
		} catch (error) {
			formProblem = error.message;
		} finally {
			saving = false;
		}
	}

	function close() {
		generating = false;
		editing = null;
	}

	function edit(payslip) {
		formProblem = '';
		status = payslip.status;
		editing = payslip;
	}
</script>

<section class="card overflow-hidden">
	<div class="flex flex-wrap items-center justify-between gap-3 px-5 py-5 sm:px-6">
		<div>
			<h2 class="text-base font-semibold tracking-tight">Payslips</h2>
			<p class="mt-1 text-sm text-[#675d77]">
				Generate monthly payslips and update payment status.
			</p>
		</div>
		<button
			type="button"
			class="btn btn-primary"
			onclick={() => {
				formProblem = '';
				generating = true;
			}}
		>
			<CirclePlus size={16} aria-hidden="true" /> Generate payslip
		</button>
	</div>
	{#if loading}
		<p class="border-t border-[#eeebf5] px-6 py-6 text-sm text-[#675d77]" role="status">
			Loading payslips…
		</p>
	{:else if problem}
		<div class="notice m-4 flex flex-wrap items-center justify-between gap-3" role="alert">
			<span>{problem}</span><button type="button" class="btn btn-secondary" onclick={() => retry++}>
				Retry
			</button>
		</div>
	{:else if !payslips.length}
		<div class="empty border-t border-[#eeebf5] px-6 py-8 text-center">
			<ReceiptText size={23} class="mx-auto mb-3 text-[#6145dc]" aria-hidden="true" />
			<p class="text-sm font-semibold">No payslips</p>
			<p class="mt-1 text-sm text-[#675d77]">
				Generate a payslip for a month with an effective salary.
			</p>
		</div>
	{:else}
		<div class="overflow-x-auto border-t border-[#eeebf5]">
			<table class="table w-full min-w-[620px] text-sm">
				<thead>
					<tr>
						<th scope="col">Period</th><th scope="col">Gross</th><th scope="col">Net pay</th><th
							scope="col"
						>
							Status
						</th><th scope="col">Paid on</th><th scope="col">
							<span class="sr-only">Actions</span>
						</th>
					</tr>
				</thead>
				<tbody>
					{#each payslips as item (item.id)}
						<tr>
							<td class="font-semibold">{months[item.payMonth - 1]} {item.payYear}</td>
							<td>{money(item.gross)}</td>
							<td>{money(item.netPay)}</td>
							<td><span class="badge">{label(item.status)}</span></td>
							<td>{date(item.paidOn)}</td>
							<td>
								<button
									type="button"
									class="btn btn-secondary !p-2"
									aria-label={`Update payslip status for ${months[item.payMonth - 1]} ${item.payYear}`}
									onclick={() => edit(item)}
								>
									<Pencil size={15} aria-hidden="true" />
								</button>
							</td>
						</tr>
					{/each}
				</tbody>
			</table>
		</div>
	{/if}
</section>

{#if generating || editing}
	<RecordDialog
		title={editing ? 'Update payslip status' : 'Generate payslip'}
		busy={saving}
		{close}
	>
		<form onsubmit={save} class="space-y-4">
			<fieldset disabled={saving} class="grid gap-3 sm:grid-cols-2">
				{#if editing}
					<label class="label">
						Status
						<select name="status" class="field" bind:value={status}>
							{#each statuses as option (option)}<option value={option}>
									{label(option)}
								</option>{/each}
						</select>
					</label>
					{#if status === 'PAID'}<label class="label">
							Paid on <input
								name="paidOn"
								type="date"
								class="field"
								value={editing.paidOn ?? todayIso}
								max={todayIso}
								required
							/>
						</label>{/if}
				{:else}
					<label class="label">
						Month
						<select name="month" class="field" value={today.getMonth() + 1} required>
							{#each months as month, index (month)}<option value={index + 1}>
									{month}
								</option>{/each}
						</select>
					</label>
					<label class="label">
						Year <input
							name="year"
							type="number"
							class="field"
							value={today.getFullYear()}
							min="1000"
							max="9999"
							required
						/>
					</label>
				{/if}
			</fieldset>
			{#if formProblem}<p class="notice" role="alert">{formProblem}</p>{/if}
			<div class="flex justify-end gap-2">
				<button type="button" class="btn btn-secondary" disabled={saving} onclick={close}>
					Cancel
				</button>
				<button type="submit" class="btn btn-primary" disabled={saving}>
					{saving ? 'Saving…' : editing ? 'Save status' : 'Generate payslip'}
				</button>
			</div>
		</form>
	</RecordDialog>
{/if}
