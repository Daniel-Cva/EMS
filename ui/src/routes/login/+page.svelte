<script>
	import { goto } from '$app/navigation';
	import { onMount } from 'svelte';

	onMount(() => {
		void goto('/auth/login', { replace: true });
	});
</script>

<a href="/auth/login">Sign in</a>
