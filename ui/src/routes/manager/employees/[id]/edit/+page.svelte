<script>
	import { page } from '$app/state';
	import EmployeeForm from '#lib/employee/EmployeeForm.svelte';
</script>

<EmployeeForm id={page.params.id} base="/manager" />
