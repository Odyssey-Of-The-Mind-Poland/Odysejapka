<script lang="ts">
    import {formatScore, issuesOf, type DtScoringEntry, type DtSheetEntry, type Issue, type JudgeColumn, type JudgeCount} from "$lib/utils/form-results";
    import * as Input from "$lib/components/ui/input/index.js";
    import ObjectiveJudgeInput from "./ObjectiveJudgeInput.svelte";
    import SubjectiveJudgeInput from "./SubjectiveJudgeInput.svelte";
    import {Checkbox} from "$lib/components/ui/checkbox";
    import DtEntriesTable from "./DtEntriesTable.svelte";
    import CircleAlertIcon from "@lucide/svelte/icons/circle-alert";
    import TriangleAlertIcon from "@lucide/svelte/icons/triangle-alert";

    const {
        dtEntry = $bindable(),
        columns,
        judges,
        isFo = false,
        showNoElementColumn = false,
        nestingLevel = 0,
        entryIndex = 0,
        issues = []
    }: {
        dtEntry: DtSheetEntry;
        columns: JudgeColumn[];
        judges: JudgeCount;
        isFo: boolean;
        showNoElementColumn?: boolean;
        nestingLevel?: number;
        entryIndex?: number;
        issues?: Issue[];
    } = $props();

    function columnLabel(column: JudgeColumn): string {
        return `Sędzia ${column.type.toUpperCase()}${column.judge}`;
    }

    // Same numbering as the printed form: "1." on top, "a." below, nothing deeper.
    let displayLabel = $derived(
        nestingLevel === 0 ? `${dtEntry.sortIndex + 1}.`
            : nestingLevel === 1 ? `${String.fromCharCode(97 + entryIndex)}.`
                : ''
    );

    let entryErrors = $derived(issuesOf(issues, dtEntry.id, 'ERROR'));
    let entryAnomalies = $derived(issuesOf(issues, dtEntry.id, 'ANOMALY'));
    let entryMissing = $derived(issuesOf(issues, dtEntry.id, 'MISSING'));
</script>

{#if dtEntry.kind === 'SECTION' || dtEntry.kind === 'GROUP'}
    <div class="flex items-baseline justify-between gap-2 px-3 py-3 bg-muted/30 lg:px-5">
        <div class="flex items-baseline gap-2">
            {#if displayLabel}
                <span class="text-sm font-bold text-foreground tabular-nums">{displayLabel}</span>
            {/if}
            <span class="font-semibold text-foreground">{dtEntry.name}</span>
        </div>
        {#if dtEntry.kind === 'GROUP'}
            <!-- A group is one element on the printed form, worth the sum of its entries. -->
            <span class="text-xs text-muted-foreground tabular-nums">Suma grupy: {formatScore(dtEntry.score)}</span>
        {/if}
    </div>

    {#if dtEntry.entries.length > 0}
        <div class="border-l-2 border-primary/20 ml-2 lg:ml-5">
            <DtEntriesTable
                bind:entries={dtEntry.entries}
                {judges}
                {isFo}
                nested={true}
                nestingLevel={nestingLevel + 1}
                parentColumns={columns}
                parentShowNoElementColumn={showNoElementColumn}
                {issues}
            />
        </div>
    {/if}
{:else}
    <!-- Svelte does not narrow a bindable prop, so the scoring branch works on a typed alias. -->
    {@const entry = dtEntry as DtScoringEntry}
    {@const scoring = entry.scoring}
    <div id="field-entry-{entry.id}" data-missing={entryMissing.length > 0 ? 'blank' : undefined} class="flex flex-col gap-3 px-3 py-3 transition-colors hover:bg-muted/30 group lg:flex-row lg:items-start lg:gap-4 lg:px-5 {entryErrors.length > 0 ? 'border-l-3 border-l-destructive bg-destructive/5' : entryMissing.length > 0 ? 'border-l-3 border-l-blue-500' : entryAnomalies.length > 0 ? 'border-l-3 border-l-amber-500 bg-amber-500/5' : ''}">
        <div class="min-w-0 lg:flex-1 lg:pt-1.5">
            <div class="flex items-start gap-2">
                {#if displayLabel}
                    <span class="text-sm text-muted-foreground font-mono tabular-nums shrink-0 pt-0.5">
                        {displayLabel}
                    </span>
                {/if}
                <div class="flex flex-col gap-0.5">
                    <span class="text-sm font-medium text-foreground">{entry.name}</span>
                    {#each entryErrors as error}
                        <div class="flex items-center gap-1">
                            <CircleAlertIcon class="size-3 text-destructive shrink-0" />
                            <span class="text-xs text-destructive">{error.message}</span>
                        </div>
                    {/each}
                    {#each entryMissing as missing}
                        <span class="text-xs text-blue-600 dark:text-blue-400">{missing.message}</span>
                    {/each}
                    {#each entryAnomalies as anomaly}
                        <div class="flex items-center gap-1">
                            <TriangleAlertIcon class="size-3 text-amber-600 shrink-0" />
                            <span class="text-xs text-amber-600">{anomaly.message}</span>
                        </div>
                    {/each}
                </div>
            </div>
        </div>

        <!-- Judge inputs. Below `lg` these wrap into a 2-up grid; four
             88px fields plus the 16rem no-element column never fit 390px. -->
        <div class="grid grid-cols-2 gap-2 lg:flex lg:items-start lg:shrink-0">
            {#each columns as column}
                {@const slots = entry[column.type]}
                {#if !(column.judge in slots)}
                    <!-- This judge type does not score the entry. -->
                    <div class="hidden lg:block lg:w-[5.5rem]"></div>
                {:else if scoring.scoringType === 'OBJECTIVE' && scoring.objectiveBucket}
                    <ObjectiveJudgeInput
                        objectiveBucketName={scoring.objectiveBucket}
                        label={columnLabel(column)}
                        navColumn={`${column.type}${column.judge}`}
                        bind:value={slots[column.judge]}
                        disabled={entry.noElement}
                    />
                {:else if scoring.scoringType === 'SUBJECTIVE' && scoring.subjectiveRange}
                    <SubjectiveJudgeInput
                        subjectiveRangeName={scoring.subjectiveRange}
                        {isFo}
                        label={columnLabel(column)}
                        navColumn={`${column.type}${column.judge}`}
                        bind:value={slots[column.judge]}
                        disabled={entry.noElement}
                    />
                {:else}
                    <div class="hidden lg:block lg:w-[5.5rem]"></div>
                {/if}
            {/each}

            {#if showNoElementColumn}
                <div class="col-span-2 flex flex-col items-center justify-center gap-1.5 border-t border-border pt-2 lg:col-span-1 lg:w-[16rem] lg:ml-2 lg:border-t-0 lg:border-l lg:pl-2 lg:pt-0">
                    {#if scoring.noElementEnabled}
                        <div class="flex items-center gap-2">
                            <Checkbox id="no-element-{entry.id}" bind:checked={entry.noElement} />
                            <!-- The column header carries this label from `lg` up. -->
                            <label for="no-element-{entry.id}" class="text-xs text-muted-foreground lg:hidden">
                                Brak elementu
                            </label>
                        </div>
                        {#if entry.noElement}
                            <Input.Input
                                type="text"
                                bind:value={entry.noElementComment}
                                class="w-full h-7 text-xs"
                                placeholder="Komentarz..."
                                maxlength={100}
                            />
                            <span class="text-[10px] text-muted-foreground">Element liczony jako 0 pkt</span>
                        {/if}
                    {/if}
                </div>
            {/if}
        </div>
    </div>
{/if}
