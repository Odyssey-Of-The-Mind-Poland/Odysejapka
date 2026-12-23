// Types of the team sheet API (`/api/v1/form/{performanceId}/result`), mirroring
// `odyseja.odysejapka.form.sheet` on the backend.

export type ScoringRule = {
    scoringType: 'SUBJECTIVE' | 'OBJECTIVE';
    noElementEnabled: boolean;
    judges: 'A' | 'B' | 'A_PLUS_B';
    subjectiveRange?: string | null;
    objectiveBucket?: string | null;
};

/** One slot per judge (1-based). Inputs may hold strings until saved. */
export type JudgeSlots = Record<number, number | string | null>;

type DtSheetEntryBase = {
    id: number;
    name: string;
    translation?: string | null;
    sortIndex: number;
    score: number;
};

export type DtScoringEntry = DtSheetEntryBase & {
    kind: 'SCORING';
    scoring: ScoringRule;
    /** Slots exist only for the judge types scoring this entry. */
    a: JudgeSlots;
    b: JudgeSlots;
    noElement: boolean;
    noElementComment?: string | null;
};

export type DtSectionEntry = DtSheetEntryBase & {
    kind: 'SECTION' | 'GROUP';
    entries: DtSheetEntry[];
};

export type DtSheetEntry = DtScoringEntry | DtSectionEntry;

export type StyleEntry = {
    id: number;
    name: string;
    translation?: string | null;
    styleType: 'PREDEFINED' | 'FREE_TEAM_CHOICE';
    sortIndex: number;
};

export type PenaltyEntry = {
    id: number;
    name: string;
    translation?: string | null;
    sortIndex: number;
    penaltyType: 'RANGE' | 'DISCRETE' | 'SINGLE' | 'ZERO_BALSA' | 'OVERTIME';
    penaltyRange?: { min: number; max: number };
    penaltyDiscrete?: { values: number[] };
    penaltySingle?: { value: number };
    /** OVERTIME only: points per every started number of seconds over the regular time. */
    penaltyOvertime?: { points: number; seconds: number };
};


/** Inputs may hold strings or be cleared until saved. */
export type PerformanceTime = { minutes: number | string | null; seconds: number | string | null };

export type StyleSheetEntry = {
    entry: StyleEntry;
    scores: JudgeSlots;
    styleName?: string | null;
    score: number | null;
};

/** One given penalty; a penalty type can be given several times, [id] tells them apart. */
export type PenaltySheetEntry = {
    id: string;
    entry: PenaltyEntry;
    points: number | string | null;
    zeroBalsa: boolean;
    comment?: string | null;
};

export type WeightHeld = { weights: number[] };

export type JudgeCount = { dtA: number; dtB: number; style: number };

/** A DT judge column of the table: judge type and its 1-based number. */
export type JudgeColumn = { type: 'a' | 'b'; judge: number };

export type SheetScores = {
    dt: number;
    style: number;
    penalty: number;
    /** Kilograms, problem 4 only. Scaled separately in the results, not part of the total. */
    weight: number | null;
    total: number;
};

export type TeamSheet = {
    performance: {
        performanceId: number;
        teamName: string;
        cityName: string;
        problem: number;
        age: number;
        isFo: boolean;
    };
    judges: JudgeCount;
    performanceAt: string;
    performanceTime: PerformanceTime;
    dtEntries: DtSheetEntry[];
    styleEntries: StyleSheetEntry[];
    /** Penalty types defined in the form; any of them can be added to [penaltyEntries] multiple times. */
    availablePenalties: PenaltyEntry[];
    /** Given penalties in the order of the form; the overtime one is computed by the backend from the saved performance time. */
    penaltyEntries: PenaltySheetEntry[];
    weightHeld: WeightHeld | null;
    scores: SheetScores;
};

export type Issue = {
    field: 'ENTRY' | 'PENALTY' | 'PERFORMANCE_AT' | 'PERFORMANCE_TIME' | 'WEIGHT_HELD';
    /** For PENALTY the penalty's type. */
    entryId: number | null;
    /** Set for PENALTY only. */
    penaltyId?: string | null;
    rule: string;
    message: string;
    severity: 'MISSING' | 'ERROR' | 'ANOMALY';
};

export type FormState = 'NOT_SCORED' | 'IN_PROGRESS' | 'ERROR' | 'ANOMALY' | 'APPROVED' | 'SCORED';

export type TeamSheetView = {
    sheet: TeamSheet;
    issues: Issue[];
    state: FormState;
    approved: boolean;
    ranatra: boolean;
    canPreview: boolean;
};

export type SubmissionRequest = {
    performanceAt: string;
    performanceTime: { minutes: number; seconds: number };
    dt: Array<{
        entryId: number;
        a: Record<number, number | null>;
        b: Record<number, number | null>;
        noElement: boolean;
        comment: string | null;
    }>;
    style: Array<{ entryId: number; scores: Record<number, number | null>; styleName: string | null }>;
    penalties: Array<{ entryId: number; id: string; points: number | null; zeroBalsa: boolean; comment: string | null }>;
    weightsHeld: number[];
};

export function issuesOf(issues: Issue[], entryId: number, severity: Issue['severity']): Issue[] {
    return issues.filter((i) => i.field === 'ENTRY' && i.entryId === entryId && i.severity === severity);
}

export function penaltyIssuesOf(issues: Issue[], penaltyId: string, severity: Issue['severity']): Issue[] {
    return issues.filter((i) => i.field === 'PENALTY' && i.penaltyId === penaltyId && i.severity === severity);
}

export function fieldIssue(issues: Issue[], field: Exclude<Issue['field'], 'ENTRY' | 'PENALTY'>): Issue | undefined {
    return issues.find((i) => i.field === field);
}

const isBlank = (value: number | string | null | undefined) =>
	value === null || value === undefined || String(value).trim() === '';

/** What is still not filled in for a `MISSING` issue, or `null` once it has been typed in (saved or not). */
function missingText(issue: Issue, sheet: TeamSheet): string | null {
	if (issue.field === 'PERFORMANCE_AT') return sheet.performanceAt ? null : 'do uzupełnienia';
	if (issue.field === 'PERFORMANCE_TIME') {
		const { minutes, seconds } = sheet.performanceTime;
		return Number(minutes) || Number(seconds) ? null : 'do uzupełnienia';
	}
	if (issue.field === 'PENALTY') {
		const penalty = sheet.penaltyEntries.find((p) => p.id === issue.penaltyId);
		return penalty && isBlank(penalty.comment) ? 'brakuje komentarza' : null;
	}

	const style = sheet.styleEntries.find((e) => e.entry.id === issue.entryId);
	const dt = scoringEntries(sheet.dtEntries).find((e) => e.id === issue.entryId);
	if (dt?.noElement) return isBlank(dt.noElementComment) ? 'brakuje komentarza' : null;

	const slots: [string, JudgeSlots][] = style
		? [['', style.scores]]
		: dt
			? [['A', dt.a], ['B', dt.b]]
			: [];
	const judges = slots.flatMap(([type, scores]) =>
		Object.entries(scores)
			.filter(([, score]) => isBlank(score))
			.map(([judge]) => `${type}${judge}`)
	);
	if (judges.length === 0) return null;
	return `brakuje: ${judges.length === 1 ? 'sędzia' : 'sędziowie'} ${judges.join(', ')}`;
}

/** Saved issues, without the missing values that have been typed in since. */
export function liveIssues(issues: Issue[], sheet: TeamSheet): Issue[] {
	return issues.flatMap((issue) => {
		if (issue.severity !== 'MISSING') return [issue];
		const message = missingText(issue, sheet);
		return message ? [{ ...issue, message }] : [];
	});
}

/** Id of the element of the sheet page an issue is about. */
export function issueAnchor(issue: Issue): string {
	if (issue.field === 'ENTRY') return `field-entry-${issue.entryId}`;
	if (issue.field === 'PENALTY') return `field-penalty-${issue.penaltyId}`;
	return `field-${issue.field.toLowerCase().replace('_', '-')}`;
}

/** Name of the thing an issue is about, for lists of issues. */
export function issueLabel(issue: Issue, sheet: TeamSheet): string {
	switch (issue.field) {
		case 'PERFORMANCE_AT':
			return 'Godzina występu';
		case 'PERFORMANCE_TIME':
			return 'Czas trwania';
		case 'WEIGHT_HELD':
			return 'Ciężary';
		case 'PENALTY': {
			const penalty = sheet.penaltyEntries.find((p) => p.id === issue.penaltyId);
			return `Karne: ${penalty?.entry.name ?? ''}`;
		}
		case 'ENTRY': {
			const style = sheet.styleEntries.find((e) => e.entry.id === issue.entryId);
			if (style) return `Styl: ${style.entry.name}`;
			const dt = scoringEntries(sheet.dtEntries).find((e) => e.id === issue.entryId);
			return `DT: ${dt?.name ?? ''}`;
		}
	}
}

export function scoringEntries(entries: DtSheetEntry[]): DtScoringEntry[] {
    return entries.flatMap((e) => (e.kind === 'SCORING' ? [e] : scoringEntries(e.entries)));
}

function toNumberOrNull(value: number | string | null | undefined): number | null {
    if (value === null || value === undefined || value === '') return null;
    const num = typeof value === 'string' ? Number(value) : value;
    return isNaN(num) ? null : num;
}

function toNumbers(slots: JudgeSlots): Record<number, number | null> {
    return Object.fromEntries(Object.entries(slots).map(([judge, v]) => [judge, toNumberOrNull(v)]));
}

function blankToNull(value: string | null | undefined): string | null {
    const trimmed = (value ?? '').trim();
    return trimmed === '' ? null : trimmed;
}

/** Request saving everything currently entered on the sheet. */
export function buildSubmission(sheet: TeamSheet): SubmissionRequest {
    return {
        performanceAt: String(sheet.performanceAt ?? '').trim(),
        performanceTime: {
            minutes: toNumberOrNull(sheet.performanceTime?.minutes) ?? 0,
            seconds: toNumberOrNull(sheet.performanceTime?.seconds) ?? 0
        },
        dt: scoringEntries(sheet.dtEntries).map((e) => ({
            entryId: e.id,
            a: toNumbers(e.a),
            b: toNumbers(e.b),
            noElement: e.noElement,
            comment: e.noElement ? blankToNull(e.noElementComment) : null
        })),
        style: sheet.styleEntries.map((e) => ({
            entryId: e.entry.id,
            scores: toNumbers(e.scores),
            styleName: blankToNull(e.styleName)
        })),
        penalties: sheet.penaltyEntries
            .filter((e) => e.entry.penaltyType !== 'OVERTIME')
            .map((e) => ({
            entryId: e.entry.id,
            id: e.id,
            points: e.entry.penaltyType === 'ZERO_BALSA' ? null : toNumberOrNull(e.points),
            zeroBalsa: e.entry.penaltyType === 'ZERO_BALSA' && e.zeroBalsa,
            comment: blankToNull(e.comment)
        })),
        weightsHeld: sheet.weightHeld?.weights ?? []
    };
}

export function formatScore(value: number | null | undefined): string {
    if (value === null || value === undefined) return '—';
    return value.toLocaleString('pl-PL', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}
