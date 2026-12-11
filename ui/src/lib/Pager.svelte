<script>
	import ChevronLeft from '@lucide/svelte/icons/chevron-left';
	import ChevronRight from '@lucide/svelte/icons/chevron-right';
	let { result, change } = $props();
</script>

{#if result?.totalElements}
	<div class="pagination">
		<p>
			Showing {result.page * result.size + 1}–{Math.min(
				result.totalElements,
				(result.page + 1) * result.size
			)} of {result.totalElements}
		</p>
		{#if result.totalPages > 1}
			<nav aria-label="Pagination" class="flex items-center gap-1">
				<button
					class="icon-button"
					aria-label="Previous page"
					type="button"
					disabled={!result.page}
					onclick={() => change(result.page - 1)}
				>
					<ChevronLeft size={18} />
				</button>
				<span class="px-2 font-bold">{result.page + 1} / {result.totalPages}</span>
				<button
					class="icon-button"
					aria-label="Next page"
					type="button"
					disabled={result.page + 1 >= result.totalPages}
					onclick={() => change(result.page + 1)}
				>
					<ChevronRight size={18} />
				</button>
			</nav>
		{/if}
	</div>
{/if}
