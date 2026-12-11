export const sections = [
	{
		title: 'Job',
		fields: [
			{ key: 'firstName', label: 'First name', required: true, max: 60 },
			{ key: 'lastName', label: 'Last name', required: true, max: 60 },
			{ key: 'designation', label: 'Designation', required: true, max: 100 },
			{ key: 'departmentId', label: 'Department' },
			{ key: 'status', label: 'Status', options: ['ACTIVE', 'ON_LEAVE', 'RESIGNED', 'TERMINATED'] },
			{
				key: 'employmentType',
				label: 'Employment type',
				options: ['FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERN']
			},
			{ key: 'dateOfJoining', label: 'Joining date', type: 'date', required: true },
			{ key: 'dateOfExit', label: 'Exit date', type: 'date' },
			{ key: 'workLocation', label: 'Work location', max: 100 },
			{ key: 'workEmail', label: 'Work email', type: 'email', required: true, max: 120 },
			{ key: 'reportingManagerId', label: 'Reporting manager employee ID', type: 'number' }
		]
	},
	{
		title: 'Personal',
		fields: [
			{ key: 'dateOfBirth', label: 'Date of birth', type: 'date', required: true },
			{
				key: 'phone',
				label: 'Phone',
				type: 'tel',
				required: true,
				pattern: '\\+?[0-9][0-9 \\(\\)\\-]{6,18}'
			},
			{ key: 'personalEmail', label: 'Personal email', type: 'email', max: 120 },
			{ key: 'gender', label: 'Gender', max: 20 },
			{ key: 'maritalStatus', label: 'Marital status', max: 20 },
			{ key: 'currentAddress', label: 'Current address', max: 500, multiline: true },
			{ key: 'permanentAddress', label: 'Permanent address', max: 500, multiline: true },
			{ key: 'emergencyContactName', label: 'Emergency contact name', max: 100 },
			{
				key: 'emergencyContactPhone',
				label: 'Emergency contact phone',
				type: 'tel',
				pattern: '\\+?[0-9][0-9 \\(\\)\\-]{6,18}'
			},
			{ key: 'emergencyContactRelation', label: 'Emergency contact relationship', max: 50 }
		]
	},
	{
		title: 'Payroll identity',
		fields: [
			{ key: 'bankName', label: 'Bank name', max: 100 },
			{ key: 'bankAccountNumber', label: 'Bank account number', pattern: '[0-9]{4,64}' },
			{ key: 'bankIfsc', label: 'IFSC', pattern: '[A-Za-z]{4}0[A-Za-z0-9]{6}', uppercase: true },
			{ key: 'panNumber', label: 'PAN', pattern: '[A-Za-z]{5}[0-9]{4}[A-Za-z]', uppercase: true },
			{ key: 'uanNumber', label: 'UAN', pattern: '[0-9]{12}' }
		]
	}
];
