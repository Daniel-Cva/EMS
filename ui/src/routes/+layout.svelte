<script>
	import '@fontsource-variable/manrope';
	import './layout.css';
	import CircleExclamationPoint from '@lucide/svelte/icons/circle-exclamation-point';
	import CircleCheck from '@lucide/svelte/icons/circle-check';
	import X from '@lucide/svelte/icons/x';
	import { toasts } from '#lib/api.js';

	let { children } = $props();
</script>

<svelte:head>
	<meta name="theme-color" content="#f7f7fc" />
</svelte:head>

{@render children()}

{#if $toasts}
	<div class="toast" role="status">
		{#if $toasts.kind === 'error'}<CircleExclamationPoint
				size={19}
				class="text-rose-600"
			/>{:else}<CircleCheck size={19} class="text-emerald-600" />{/if}
		<span>{$toasts.message}</span>
		<button
			class="icon-button"
			type="button"
			aria-label="Dismiss notification"
			onclick={() => toasts.set(null)}
		>
			<X size={16} />
		</button>
	</div>
{/if}
