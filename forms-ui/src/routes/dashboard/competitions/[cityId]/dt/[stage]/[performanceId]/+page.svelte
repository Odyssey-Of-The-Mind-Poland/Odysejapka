<script lang="ts">
	import { Spinner } from '$lib/components/ui/spinner';
	import { Button } from '$lib/components/ui/button/index.js';
	import { createOdysejaQuery, createPutMutation } from '$lib/queries';
	import { page } from '$app/state';
	import { toast } from 'svelte-sonner';
	import {
		buildSubmission,
		fieldIssue,
		issueAnchor,
		liveIssues,
		type TeamSheet,
		type TeamSheetView,
		type SubmissionRequest,
		type Issue
	} from '$lib/utils/form-results';
	import * as Input from '$lib/components/ui/input/index.js';
	import * as Label from '$lib/components/ui/label/index.js';
	import PerformanceTimeFields from './PerformanceTimeFields.svelte';
	import DtEntriesTable from './DtEntriesTable.svelte';
	import StyleEntriesTable from './StyleEntriesTable.svelte';
	import PenaltyEntriesTable from './PenaltyEntriesTable.svelte';
	import WeightHeldEntriesTable from './WeightHeldEntriesTable.svelte';
	import FileTextIcon from '@lucide/svelte/icons/file-text';
	import SaveIcon from '@lucide/svelte/icons/save';
	import CheckIcon from '@lucide/svelte/icons/check';
	import ArrowLeftIcon from '@lucide/svelte/icons/arrow-left';
	import { currentUser } from '$lib/userStore';
	import RequirePermission from '$lib/components/RequirePermission.svelte';
	import PencilIcon from '@lucide/svelte/icons/pencil';
	import { Switch } from '$lib/components/ui/switch/index.js';
	import ChatBubble from './ChatBubble.svelte';
	import ChatPanel from './ChatPanel.svelte';
	import IssuesPanel from './IssuesPanel.svelte';
	import ArrowDownIcon from '@lucide/svelte/icons/arrow-down';

	let cityId = $derived(Number(page.params.cityId));
	let stageParam = $derived(page.params.stage);
	let performanceIdParam = $derived(String(page.params.performanceId));

	let isChatOpen = $state(false);

	let stageUrl = $derived(`/dashboard/competitions/${cityId}/dt/${stageParam}`);
	let teamUrl = $derived(`${stageUrl}/${performanceIdParam}`);

	let teamFormQuery = $derived(
		createOdysejaQuery<TeamSheetView>({
			queryKey: ['teamForm', performanceIdParam],
			path: `/api/v1/form/${performanceIdParam}/result`
		})
	);

	// Editable copy of the sheet; the query keeps what was last saved.
	let formData = $state<TeamSheet | null>(null);
	let savedResultsSnapshot = $state<string>('');

	let issues = $derived(formData ? liveIssues(teamFormQuery.data?.issues ?? [], formData) : []);
	let missing = $derived(issues.filter((i) => i.severity === 'MISSING'));
	let errors = $derived(issues.filter((i) => i.severity === 'ERROR'));
	let performanceAtError = $derived(fieldIssue(errors, 'PERFORMANCE_AT'));
	let performanceTimeError = $derived(fieldIssue(errors, 'PERFORMANCE_TIME'));

	let currentResultsSnapshot = $derived(formData ? JSON.stringify(buildSubmission(formData)) : '');
	let isDirty = $derived(currentResultsSnapshot !== savedResultsSnapshot);
	let isPerformanceTimeChanged = $derived.by(() => {
		const saved = teamFormQuery.data?.sheet;
		if (!formData || !saved) return false;
		const time = (sheet: TeamSheet) => JSON.stringify(buildSubmission(sheet).performanceTime);
		return time(formData) !== time(saved);
	});

	$effect(() => {
		if (teamFormQuery.data) {
			const sheet = teamFormQuery.data.sheet;
			formData = JSON.parse(JSON.stringify(sheet));
			savedResultsSnapshot = JSON.stringify(buildSubmission(sheet));
		}
	});

	let saveMutation = $derived(
		createPutMutation<unknown, SubmissionRequest>({
			path: () => `/api/v1/form/${performanceIdParam}/result`,
			queryKey: ['teamForm', performanceIdParam],
			onSuccess: () => {
				// The sheet has been loaded again by now, so these are the issues of what was just saved.
				const left = (teamFormQuery.data?.issues ?? []).filter((i) => i.severity === 'MISSING');
				if (left.length === 0) {
					toast.success('Wyniki drużyny zostały zapisane pomyślnie');
				} else {
					toast.success(`Zapisano. Zostało do uzupełnienia: ${left.length}`, {
						action: { label: 'Pokaż', onClick: () => goToIssue(left[0]) }
					});
				}
			}
		})
	);

	let user = $derived($currentUser);
	let problemNumber = $derived(teamFormQuery.data?.sheet.performance.problem);
	let canApprove = $derived(
		(user?.roles?.some((r) => r === 'ADMINISTRATOR') ||
			(user?.roles?.includes('KAPITAN') &&
				problemNumber != null &&
				user?.roles?.includes(`PROBLEM_${problemNumber}` as any))) ??
			false
	);
	let isApproved = $derived(teamFormQuery.data?.approved ?? false);

	let approveMutation = $derived(
		createPutMutation<unknown, null>({
			path: () => `/api/v1/form/${performanceIdParam}/approve`,
			queryKey: ['teamForm', performanceIdParam],
			onSuccess: () => {
				toast.success('Arkusz został zatwierdzony');
			}
		})
	);

	let ranatraMutation = $derived(
		createPutMutation<{ ranatra: boolean }, null>({
			path: () => `/api/v1/form/${performanceIdParam}/ranatra`,
			queryKey: ['teamForm', performanceIdParam],
			onSuccess: (data) => {
				toast.success(data.ranatra ? 'Ranatra oznaczona' : 'Ranatra usunięta');
			}
		})
	);
	let isRanatra = $derived(teamFormQuery.data?.ranatra ?? false);

	function handleSave() {
		if (!formData) return;

		const request = buildSubmission(formData);
		saveMutation.mutate(request);
	}

	function goToIssue(issue: Issue) {
		const target = document.getElementById(issueAnchor(issue));
		if (!target) return;
		target.scrollIntoView({ behavior: 'smooth', block: 'center' });
		const inputs = [...target.querySelectorAll<HTMLInputElement>('input:not([disabled])')];
		(inputs.find((input) => input.value === '') ?? inputs[0])?.focus({ preventScroll: true });
	}

	// Each use goes to the next missing value.
	let nextMissing = 0;
	function goToNextMissing() {
		goToIssue(missing[nextMissing++ % missing.length]);
	}

	function handleApprove() {
		const blocking = [...missing, ...errors];
		if (blocking.length > 0) {
			toast.error(
				`Nie można zatwierdzić. Do uzupełnienia: ${missing.length}, błędy: ${errors.length}`
			);
			goToIssue(blocking[0]);
			return;
		}
		approveMutation.mutate(null);
	}

	function handleToggleRanatra() {
		ranatraMutation.mutate(null);
	}
</script>

<div class="flex flex-col gap-8 pb-20 sm:pb-0">
	{#if problemNumber != null}
		<div class="-mb-4 flex justify-end">
			<RequirePermission role="ADMINISTRATOR">
				<Button variant="outline" size="sm" href={`/dashboard/editor/${problemNumber}`}>
					<PencilIcon class="mr-1.5 size-4" />
					Edytuj formularz
				</Button>
			</RequirePermission>
		</div>
	{/if}
	<!-- Header -->
	<div class="bg-card overflow-hidden rounded-xl border shadow-sm">
		<div
			class="flex flex-col justify-between gap-4 px-4 py-4 sm:flex-row sm:items-center sm:px-6 sm:py-5"
		>
			<div class="flex items-center gap-4">
				<a
					href={stageUrl}
					class="bg-primary text-primary-foreground hover:bg-primary/90 flex size-10 shrink-0 cursor-pointer items-center justify-center rounded-full transition-colors"
				>
					<ArrowLeftIcon class="size-5" />
				</a>
				<div class="flex flex-col gap-1">
					<div class="text-muted-foreground flex items-center gap-2 text-xs">
						<span>Arkusz Długoterminowy</span>
					</div>
					{#if formData}
						<h1 class="text-xl font-semibold tracking-tight">
							{formData.performance.teamName} – {formData.performance.cityName}
						</h1>
						<div class="text-muted-foreground flex items-center gap-2 text-sm">
							<span>Problem {formData.performance.problem}</span>
							<span>·</span>
							<span>{formData.performance.age} Grupa wiekowa</span>
						</div>
					{:else}
						<h1 class="text-xl font-semibold tracking-tight">Formularz drużyny</h1>
					{/if}
				</div>
			</div>

			<div
				class="bg-background/95 fixed inset-x-0 bottom-0 z-40 flex items-center gap-2 border-t px-4 py-3 pb-[max(0.75rem,env(safe-area-inset-bottom))] backdrop-blur sm:static sm:z-auto sm:shrink-0 sm:border-0 sm:bg-transparent sm:p-0 sm:pb-0 sm:backdrop-blur-none [&>*]:flex-1 sm:[&>*]:flex-none"
			>
				{#if missing.length > 0}
					<Button variant="outline" class="text-blue-600 dark:text-blue-400" onclick={goToNextMissing}>
						Zostało {missing.length}
						<ArrowDownIcon class="size-4" />
					</Button>
				{/if}
				<Button
					variant="outline"
					class={missing.length > 0 ? 'hidden sm:inline-flex' : ''}
					href={`${teamUrl}/preview`}
					data-sveltekit-reload
					disabled={isDirty || !(teamFormQuery.data?.canPreview ?? false) || !isApproved}
				>
					Podgląd
				</Button>
				{#if canApprove}
					<Button
						class="bg-green-600 text-white hover:bg-green-700"
						onclick={handleApprove}
						disabled={approveMutation.isPending ||
							isDirty ||
							isApproved}
					>
						<CheckIcon class="size-4" />
						{approveMutation.isPending ? 'Zatwierdzanie...' : 'Zatwierdź arkusz'}
					</Button>
				{/if}
				<Button onclick={handleSave} disabled={saveMutation.isPending || !formData || !isDirty}>
					<SaveIcon class="size-4" />
					{saveMutation.isPending ? 'Zapisywanie...' : 'Zapisz'}
				</Button>
			</div>
		</div>
		{#if canApprove}
			<div class="flex items-center justify-end gap-2 px-6 pb-4">
				<Label.Root
					for="ranatra-toggle"
					class="text-sm {isRanatra ? 'text-primary font-medium' : 'text-muted-foreground'}"
				>
					Ranatra
				</Label.Root>
				<Switch
					id="ranatra-toggle"
					checked={isRanatra}
					onCheckedChange={handleToggleRanatra}
					disabled={ranatraMutation.isPending}
				/>
			</div>
		{/if}
	</div>

	<!-- Content -->
	{#if teamFormQuery.isPending}
		<div class="flex flex-col items-center justify-center gap-3 py-16">
			<Spinner size="sm" />
			<p class="text-muted-foreground text-sm">Ładowanie formularza...</p>
		</div>
	{:else if teamFormQuery.error}
		<div class="border-destructive/30 bg-destructive/5 rounded-lg border p-6 text-center">
			<p class="text-destructive font-medium">Błąd ładowania formularza</p>
			<p class="text-muted-foreground mt-1 text-sm">{String(teamFormQuery.error)}</p>
		</div>
	{:else if formData}
		<div class="flex flex-col gap-8">
			<IssuesPanel {missing} {errors} sheet={formData} onSelect={goToIssue} />

			<PerformanceTimeFields
				bind:performanceAt={formData.performanceAt}
				bind:time={formData.performanceTime}
				atError={performanceAtError?.message}
				timeError={performanceTimeError?.message}
				atMissing={fieldIssue(missing, 'PERFORMANCE_AT') !== undefined}
				timeMissing={fieldIssue(missing, 'PERFORMANCE_TIME') !== undefined}
			/>

			<DtEntriesTable
				bind:entries={formData.dtEntries}
				judges={formData.judges}
				isFo={formData.performance.isFo}
				{issues}
			/>
			{#if formData.weightHeld}
				<WeightHeldEntriesTable bind:weightHeld={formData.weightHeld} {issues} />
			{/if}
			<StyleEntriesTable bind:entries={formData.styleEntries} judgeCount={formData.judges.style} {issues} />
			<PenaltyEntriesTable
				bind:entries={formData.penaltyEntries}
				available={formData.availablePenalties ?? []}
				{issues}
				overtimeStale={isPerformanceTimeChanged}
			/>

			{#if formData.dtEntries.length === 0 && formData.styleEntries.length === 0 && (formData.availablePenalties ?? []).length === 0 && !formData.weightHeld}
				<div class="rounded-lg border border-dashed p-12 text-center">
					<FileTextIcon class="text-muted-foreground/40 mx-auto mb-3 size-10" />
					<p class="text-muted-foreground font-medium">Nie znaleziono wpisów</p>
					<p class="text-muted-foreground/70 mt-1 text-sm">Brak wpisów dla tej drużyny.</p>
				</div>
			{/if}
		</div>
	{/if}
</div>

<!-- Chat -->
{#if !isChatOpen}
	<ChatBubble unreadCount={0} onclick={() => (isChatOpen = true)} />
{/if}
{#if isChatOpen}
	<ChatPanel performanceId={performanceIdParam} onclose={() => (isChatOpen = false)} />
	<!-- Below `sm` the panel is a full-width bottom sheet with its own close
         button, and the bubble would sit on top of its message input. -->
	<div class="hidden sm:block">
		<ChatBubble unreadCount={0} onclick={() => (isChatOpen = false)} />
	</div>
{/if}

<style>
	/* Empty fields of the rows that still miss something. Penalty comments, judge scores and no element
	   comments are empty inputs with a placeholder; the time fields always show a value, so all are marked. */
	:global([data-missing='blank'] input:placeholder-shown:not(:disabled)),
	:global([data-missing='all'] input) {
		border-style: dashed;
		border-color: var(--color-blue-500);
	}
</style>
