<script>
	import Workspace from '#lib/Workspace.svelte';
	let { children, data } = $props();
</script>

{#if data.session}<Workspace session={data.session} base="/manager">
		{@render children()}
	</Workspace>{/if}
