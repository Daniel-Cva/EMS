const localDate = new Intl.DateTimeFormat('en-IN', {
	day: 'numeric',
	month: 'short',
	year: 'numeric',
	timeZone: 'UTC'
});
const currency = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });

export function label(value) {
	return value
		? String(value)
				.toLowerCase()
				.replaceAll('_', ' ')
				.replace(/^./, (letter) => letter.toUpperCase())
		: '—';
}

export function date(value) {
	return value
		? localDate.format(
				new Date(
					value.endsWith('Z') || /[+-]\d{2}:\d{2}$/.test(value)
						? value
						: value + (value.includes('T') ? 'Z' : 'T00:00:00Z')
				)
			)
		: '—';
}

export function money(value) {
	return value == null ? '—' : currency.format(value);
}

export function dateTime(value) {
	return value?.includes('T') ? date(value) + ', ' + value.slice(11, 16) : date(value);
}
