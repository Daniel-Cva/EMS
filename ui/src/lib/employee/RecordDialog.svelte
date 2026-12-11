<script>
	import { onMount } from 'svelte';
	import X from '@lucide/svelte/icons/x';

	let { title, close, busy = false, children } = $props();
	let dialog;
	let titleId = $props.id();

	onMount(() => dialog.showModal());
</script>

<dialog
	bind:this={dialog}
	aria-labelledby={titleId}
	onclose={close}
	oncancel={(event) => {
		if (busy) event.preventDefault();
	}}
	class="fixed inset-0 m-auto max-h-[88vh] w-[min(92vw,34rem)] overflow-y-auto rounded-2xl border border-[#ede9f6] bg-white p-6 text-[#211938] shadow-2xl backdrop:bg-[#1e1339]/45 sm:p-7"
>
	<div class="mb-5 flex items-start justify-between gap-4">
		<h2 id={titleId} class="text-xl font-semibold tracking-tight">{title}</h2>
		<button
			type="button"
			aria-label="Close dialog"
			class="btn btn-secondary !p-2"
			onclick={() => dialog.close()}
			disabled={busy}
		>
			<X size={16} aria-hidden="true" />
		</button>
	</div>
	{@render children()}
</dialog>
