<script>
	import { page } from '$app/state';
	import EmployeeDetail from '#lib/employee/EmployeeDetail.svelte';
</script>

<EmployeeDetail id={page.params.id} base="/manager" admin={false} />
