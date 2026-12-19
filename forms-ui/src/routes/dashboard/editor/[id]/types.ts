export type FormData = {
	dtEntries: FormEntryType[];
	styleEntries: FormEntryType[];
	penaltyEntries: FormEntryType[];
};

/** OVERTIME exists for artistic problems only, is added by the backend and cannot be added or removed in the editor. */
export type PenaltyType = 'RANGE' | 'DISCRETE' | 'SINGLE' | 'ZERO_BALSA' | 'OVERTIME';

export type JudgeTeam = {
	problem: number;
	cityId: number;
	judgeCount: JudgeCount;
}

export type JudgeCount = {
	dtA: number;
	dtB: number;
	style: number;
}

export type FormEntryType = {
	id: number | null;
	name: string;
	translation?: string;
	type: 'SCORING' | 'SECTION' | 'SCORING_GROUP' | 'STYLE' | 'PENALTY';
	scoring?: ScoringData | null;
	scoringGroup?: ScoringGroupData | null;
	styleType?: 'PREDEFINED' | 'FREE_TEAM_CHOICE';
	penaltyType?: PenaltyType | null;
	penaltyRange?: RangeData | null;
	penaltyDiscrete?: DiscreteData | null;
	penaltySingle?: SingleData | null;
	/** Rule of the OVERTIME penalty: points per every started number of seconds over the regular time. */
	penaltyOvertime?: OvertimeData | null;
	entries: FormEntryType[];
	sortIndex: number;
};

export function defaultEntry(
	type: 'SCORING' | 'SECTION' | 'SCORING_GROUP' | 'STYLE' | 'PENALTY',
	penaltyType?: PenaltyType
): FormEntryType {
	return {
		id: null,
		name: '',
		type,
		entries: [],
		sortIndex: 0,
		...(type === 'SCORING'
			? {
					scoring: {
						scoringType: 'SUBJECTIVE',
						pointsMin: 0,
						pointsMax: 100,
						judges: 'A',
						noElementEnabled: false
					}
				}
			: type === 'SCORING_GROUP'
				? {
						scoringGroup: {
							pointsMin: 0,
							pointsMax: 100
						}
					}
			: type === 'STYLE'
				? {
						styleType: 'PREDEFINED'
					}
				: type === 'PENALTY'
					? penaltyType === 'ZERO_BALSA'
						? {
								penaltyType: 'ZERO_BALSA'
							}
						: penaltyType === 'RANGE'
							? {
									penaltyType: 'RANGE',
									penaltyRange: { min: 0, max: 10 }
								}
							: penaltyType === 'DISCRETE'
								? {
										penaltyType: 'DISCRETE',
										penaltyDiscrete: { values: [0] }
									}
								: {
										penaltyType: 'SINGLE',
										penaltySingle: { value: 0 }
									}
					: {})
	};
}

export type ScoringData = {
	scoringType: 'SUBJECTIVE' | 'OBJECTIVE';
	pointsMin: number;
	pointsMax: number;
	judges: 'A' | 'B' | 'A_PLUS_B';
	noElementEnabled: boolean;
	subjectiveRange?: string | undefined;
	objectiveBucket?: string | undefined;
};

export type ScoringGroupData = {
	pointsMin: number;
	pointsMax: number;
};

export type RangeData = {
	min: number;
	max: number;
};

export type DiscreteData = {
	values: number[];
};

export type SingleData = {
	value: number;
};

export type OvertimeData = {
	points: number;
	seconds: number;
}

export type City = {
	id: number;
	name: string;
	level: string;
};