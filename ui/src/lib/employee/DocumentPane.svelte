<script>
	import BadgeCheck from '@lucide/svelte/icons/badge-check';
	import Download from '@lucide/svelte/icons/download';
	import FileText from '@lucide/svelte/icons/file-text';
	import FolderOpen from '@lucide/svelte/icons/folder-open';
	import Trash from '@lucide/svelte/icons/trash';
	import Upload from '@lucide/svelte/icons/upload';
	import { api, notify } from '#lib/api.js';
	import { date, label } from '#lib/format.js';
	import RecordDialog from './RecordDialog.svelte';

	let { id, admin } = $props();
	const types = [
		'AADHAAR',
		'PAN',
		'PASSPORT',
		'RESUME',
		'OFFER_LETTER',
		'EDUCATION_CERTIFICATE',
		'EXPERIENCE_LETTER',
		'BANK_PROOF',
		'OTHER'
	];
	let documents = $state.raw([]);
	let loading = $state(true);
	let problem = $state('');
	let retry = $state(0);
	let uploading = $state(false);
	let saving = $state(false);
	let deleting = $state.raw(null);
	let workingId = $state(null);
	let formProblem = $state('');

	async function load(employeeId, signal) {
		loading = true;
		problem = '';
		try {
			const result = await api(`/employees/${employeeId}/documents`, { signal });
			if (!signal.aborted) documents = result;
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

	function size(bytes) {
		return bytes >= 1024 * 1024
			? `${(bytes / (1024 * 1024)).toFixed(1)} MB`
			: `${Math.max(1, Math.round(bytes / 1024))} KB`;
	}

	async function upload(event) {
		event.preventDefault();
		if (saving) return;
		const body = new FormData(event.currentTarget);
		const file = body.get('file');
		if (!file?.size || file.size > 5 * 1024 * 1024) {
			formProblem = 'Choose a non-empty file no larger than 5 MB.';
			return;
		}
		saving = true;
		formProblem = '';
		try {
			await api(`/employees/${id}/documents`, { method: 'POST', body });
			uploading = false;
			retry++;
			notify('Document uploaded.');
		} catch (error) {
			formProblem = error.message;
		} finally {
			saving = false;
		}
	}

	async function download(item) {
		workingId = item.id;
		try {
			const blob = await api(`/documents/${item.id}/download`, { response: 'blob' });
			const url = URL.createObjectURL(blob);
			const link = document.createElement('a');
			link.href = url;
			link.download = item.originalFileName;
			link.click();
			setTimeout(() => URL.revokeObjectURL(url), 1000);
		} catch (error) {
			notify(error.message, 'error');
		} finally {
			workingId = null;
		}
	}

	async function verify(item) {
		workingId = item.id;
		try {
			const verified = await api(`/documents/${item.id}/verify`, { method: 'PATCH' });
			documents = documents.map((current) => (current.id === item.id ? verified : current));
			notify('Document verified.');
		} catch (error) {
			notify(error.message, 'error');
		} finally {
			workingId = null;
		}
	}

	async function removeDocument() {
		if (saving || !deleting) return;
		const target = deleting;
		saving = true;
		formProblem = '';
		try {
			await api(`/documents/${target.id}`, { method: 'DELETE' });
			documents = documents.filter((item) => item.id !== target.id);
			deleting = null;
			notify('Document deleted.');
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
			<h2 class="text-base font-semibold tracking-tight">Documents</h2>
			<p class="mt-1 text-sm text-[#675d77]">Upload and verify employment records.</p>
		</div>
		<button
			type="button"
			class="btn btn-primary"
			onclick={() => {
				formProblem = '';
				uploading = true;
			}}
		>
			<Upload size={16} aria-hidden="true" /> Upload document
		</button>
	</div>
	{#if loading}
		<p class="border-t border-[#eeebf5] px-6 py-6 text-sm text-[#675d77]" role="status">
			Loading documents…
		</p>
	{:else if problem}
		<div class="notice m-4 flex flex-wrap items-center justify-between gap-3" role="alert">
			<span>{problem}</span><button type="button" class="btn btn-secondary" onclick={() => retry++}>
				Retry
			</button>
		</div>
	{:else if !documents.length}
		<div class="empty border-t border-[#eeebf5] px-6 py-8 text-center">
			<FolderOpen size={23} class="mx-auto mb-3 text-[#6145dc]" aria-hidden="true" />
			<p class="text-sm font-semibold">No documents</p>
			<p class="mt-1 text-sm text-[#675d77]">
				Upload a PDF or image to attach it to this employee.
			</p>
		</div>
	{:else}
		<ul class="divide-y divide-[#eeebf5] border-t border-[#eeebf5]">
			{#each documents as item (item.id)}
				<li
					class="flex flex-wrap items-center justify-between gap-3 px-5 py-4 sm:flex-nowrap sm:px-6"
				>
					<div class="flex min-w-0 flex-1 items-center gap-3">
						<span
							class="grid size-10 shrink-0 place-items-center rounded-xl bg-[#f2edff] text-[#6145dc]"
						>
							<FileText size={18} aria-hidden="true" />
						</span>
						<div class="min-w-0">
							<p class="text-sm font-semibold break-words">{item.originalFileName}</p>
							<p class="mt-1 text-xs text-[#675d77]">
								{label(item.docType)} · {size(item.fileSize)} · {date(item.uploadedAt)}
							</p>
						</div>
					</div>
					<div class="flex flex-wrap items-center gap-2">
						<span class={['badge', item.verified && '!bg-[#ebf7ef] !text-[#28633b]']}>
							{item.verified ? 'Verified' : 'Unverified'}
						</span>
						<button
							type="button"
							class="btn btn-secondary !p-2"
							aria-label={`Download ${item.originalFileName}`}
							disabled={workingId !== null}
							onclick={() => download(item)}
						>
							<Download size={16} aria-hidden="true" />
						</button>
						{#if !item.verified}
							<button
								type="button"
								class="btn btn-secondary !p-2"
								aria-label={`Verify ${item.originalFileName}`}
								disabled={workingId !== null}
								onclick={() => verify(item)}
							>
								<BadgeCheck size={16} aria-hidden="true" />
							</button>
						{/if}
						{#if admin}
							<button
								type="button"
								class="btn btn-danger !p-2"
								aria-label={`Delete ${item.originalFileName}`}
								disabled={workingId !== null}
								onclick={() => {
									formProblem = '';
									deleting = item;
								}}
							>
								<Trash size={16} aria-hidden="true" />
							</button>
						{/if}
					</div>
				</li>
			{/each}
		</ul>
	{/if}
</section>

{#if uploading}
	<RecordDialog title="Upload document" busy={saving} close={() => (uploading = false)}>
		<form onsubmit={upload} class="space-y-4">
			<fieldset disabled={saving} class="grid gap-4">
				<label class="label">
					Document type
					<select class="field" name="docType" required>
						<option value="">Choose a type</option>
						{#each types as type (type)}<option value={type}>
								{['AADHAAR', 'PAN'].includes(type) ? type : label(type)}
							</option>{/each}
					</select>
				</label>
				<label class="label">
					File <input
						class="field"
						type="file"
						name="file"
						accept=".pdf,.png,.jpg,.jpeg,application/pdf,image/png,image/jpeg"
						required
					/>
				</label>
			</fieldset>
			<p class="text-xs text-[#675d77]">PDF, PNG, or JPEG up to 5 MB.</p>
			{#if formProblem}<p class="notice" role="alert">{formProblem}</p>{/if}
			<div class="flex justify-end gap-2">
				<button
					type="button"
					class="btn btn-secondary"
					disabled={saving}
					onclick={() => (uploading = false)}
				>
					Cancel
				</button>
				<button type="submit" class="btn btn-primary" disabled={saving}>
					{saving ? 'Uploading…' : 'Upload document'}
				</button>
			</div>
		</form>
	</RecordDialog>
{:else if deleting}
	<RecordDialog title="Delete document" busy={saving} close={() => (deleting = null)}>
		<p class="text-sm leading-6 text-[#675d77]">
			Delete {deleting.originalFileName} from this employee’s documents?
		</p>
		{#if formProblem}<p class="notice mt-3" role="alert">{formProblem}</p>{/if}
		<div class="mt-6 flex justify-end gap-2">
			<button
				type="button"
				class="btn btn-secondary"
				disabled={saving}
				onclick={() => (deleting = null)}
			>
				Cancel
			</button>
			<button type="button" class="btn btn-danger" disabled={saving} onclick={removeDocument}>
				{saving ? 'Deleting…' : 'Delete document'}
			</button>
		</div>
	</RecordDialog>
{/if}
