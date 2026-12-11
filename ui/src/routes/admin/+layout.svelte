<script>
	import Workspace from '#lib/Workspace.svelte';
	let { children, data } = $props();
</script>

{#if data.session}<Workspace session={data.session} base="/admin">
		{@render children()}
	</Workspace>{/if}
