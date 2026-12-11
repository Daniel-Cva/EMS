<script>
	import { goto } from '$app/navigation';
	import ArrowLeft from '@lucide/svelte/icons/arrow-left';
	import BriefcaseBusiness from '@lucide/svelte/icons/briefcase-business';
	import Landmark from '@lucide/svelte/icons/landmark';
	import UserRound from '@lucide/svelte/icons/user-round';
	import { api, notify } from '#lib/api.js';
	import { label } from '#lib/format.js';
	import { sections } from './employee-fields.js';

	let { base, id = undefined } = $props();
	let values = $state({ status: 'ACTIVE', employmentType: 'FULL_TIME' });
	let departments = $state.raw([]);
	let busy = $state(true);
	let saving = $state(false);
	let loadError = $state('');
	let error = $state('');
	let fieldErrors = $state.raw({});
	let back = $derived(base + '/employees' + (id ? '/' + id : ''));
	const fields = sections.flatMap((section) => section.fields);
	const icons = [BriefcaseBusiness, UserRound, Landmark];
	const today = new Date().toISOString().slice(0, 10);

	$effect(() => {
		const employeeId = id;
		const controller = new AbortController();
		busy = true;
		loadError = '';
		Promise.all([
			api('/departments', { signal: controller.signal }),
			employeeId ? api('/employees/' + employeeId, { signal: controller.signal }) : null
		])
			.then(([choices, employee]) => {
				departments = choices;
				values = employee
					? Object.fromEntries(fields.map(({ key }) => [key, employee[key] ?? '']))
					: { status: 'ACTIVE', employmentType: 'FULL_TIME' };
			})
			.catch((cause) => {
				if (!controller.signal.aborted) loadError = cause.message;
			})
			.finally(() => {
				if (!controller.signal.aborted) busy = false;
			});
		return () => controller.abort();
	});

	function payload() {
		return Object.fromEntries(
			fields.map(({ key, uppercase }) => {
				let value = typeof values[key] === 'string' ? values[key].trim() : values[key];
				if (uppercase && value) value = value.toUpperCase();
				return [key, value === '' || value == null ? null : value];
			})
		);
	}

	async function submit(event) {
		event.preventDefault();
		if (saving) return;
		error = '';
		fieldErrors = {};
		if (
			values.dateOfBirth >= today ||
			(values.dateOfExit && values.dateOfExit < values.dateOfJoining)
		) {
			fieldErrors =
				values.dateOfBirth >= today
					? { dateOfBirth: 'Choose a date in the past.' }
					: { dateOfExit: 'Choose a date on or after the joining date.' };
			error = 'Check the highlighted fields.';
			return;
		}
		saving = true;
		try {
			const result = await api('/employees' + (id ? '/' + id : ''), {
				method: id ? 'PUT' : 'POST',
				body: payload()
			});
			notify(id ? 'Employee details saved.' : 'Employee added.');
			await goto(base + '/employees/' + result.id);
		} catch (cause) {
			error = cause.message;
			fieldErrors = cause.fieldErrors || {};
		} finally {
			saving = false;
		}
	}
</script>

<svelte:head><title>{id ? 'Edit employee' : 'Add employee'} | PeopleOps</title></svelte:head>

<a class="eyelink mb-5" href={back}>
	<ArrowLeft size={16} />
	{id ? 'Back to employee' : 'Back to directory'}
</a>
<h1>{id ? 'Edit employee' : 'Add employee'}</h1>
<p class="muted mt-2 mb-7">
	{id
		? 'Update job, personal, and payroll details.'
		: 'Create an employee record. Fields marked * are required.'}
</p>

{#if loadError}
	<p class="notice notice-error" role="alert">{loadError}</p>
{:else if busy}
	<div class="skeleton" role="status" aria-label="Loading employee form"></div>
{:else}
	<form onsubmit={submit} class="grid gap-5">
		{#each sections as section, index (section.title)}
			{@const Icon = icons[index]}
			<section class="card p-5 sm:p-7" aria-labelledby={'section-' + index}>
				<div class="mb-6 flex items-center gap-3">
					<span class="profile-avatar"><Icon size={18} /></span>
					<h2 id={'section-' + index}>{section.title}</h2>
				</div>
				<div class="grid gap-x-5 gap-y-4 sm:grid-cols-2 lg:grid-cols-3">
					{#each section.fields as field (field.key)}
						<div class="label">
							<label for={'employee-' + field.key}>{field.label}{field.required ? ' *' : ''}</label>
							{#if field.key === 'departmentId'}
								<select
									id={'employee-' + field.key}
									name={field.key}
									class="field"
									bind:value={values[field.key]}
									aria-invalid={Boolean(fieldErrors[field.key])}
								>
									<option value="">No department</option>
									{#each departments as department (department.id)}<option value={department.id}>
											{department.name}
										</option>{/each}
								</select>
							{:else if field.options}
								<select
									id={'employee-' + field.key}
									name={field.key}
									class="field"
									bind:value={values[field.key]}
									aria-invalid={Boolean(fieldErrors[field.key])}
								>
									{#each field.options as value (value)}<option {value}>
											{label(value)}
										</option>{/each}
								</select>
							{:else if field.multiline}
								<textarea
									id={'employee-' + field.key}
									name={field.key}
									class="field"
									rows="2"
									maxlength={field.max}
									bind:value={values[field.key]}
									aria-invalid={Boolean(fieldErrors[field.key])}></textarea>
							{:else}
								<input
									id={'employee-' + field.key}
									class="field"
									class:uppercase={field.uppercase}
									name={field.key}
									type={field.type || 'text'}
									bind:value={values[field.key]}
									required={field.required}
									maxlength={field.max}
									pattern={field.pattern}
									min={field.type === 'number' ? 1 : undefined}
									aria-invalid={Boolean(fieldErrors[field.key])}
								/>
							{/if}
							{#if fieldErrors[field.key]}<span class="text-xs text-rose-700">
									{fieldErrors[field.key]}
								</span>{/if}
						</div>
					{/each}
				</div>
			</section>
		{/each}
		{#if error}<p class="notice notice-error" role="alert">{error}</p>{/if}
		<div class="flex flex-wrap justify-end gap-3">
			<a class="btn btn-secondary" href={back}>Cancel</a>
			<button class="btn btn-primary" disabled={saving}>
				{saving ? 'Saving…' : id ? 'Save changes' : 'Add employee'}
			</button>
		</div>
	</form>
{/if}
