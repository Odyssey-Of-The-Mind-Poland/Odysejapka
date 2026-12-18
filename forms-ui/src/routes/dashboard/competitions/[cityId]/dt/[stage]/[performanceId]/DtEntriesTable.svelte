<script lang="ts">
    import {declineWord} from "$lib/utils/polish-declension";
    import {scoringEntries, type DtSheetEntry, type Issue, type JudgeColumn, type JudgeCount} from "$lib/utils/form-results";
    import DtEntryRow from "./DtEntryRow.svelte";
    import ClipboardListIcon from "@lucide/svelte/icons/clipboard-list";
    import {Badge} from "$lib/components/ui/badge/index.js";

    const {
        entries = $bindable(),
        judges,
        isFo = false,
        nested = false,
        nestingLevel = 0,
        parentColumns,
        parentShowNoElementColumn,
        issues = [],
    }: {
        entries: DtSheetEntry[];
        judges: JudgeCount;
        isFo: boolean;
        nested?: boolean;
        nestingLevel?: number;
        parentColumns?: JudgeColumn[];
        parentShowNoElementColumn?: boolean;
        issues?: Issue[];
    } = $props();

    // A and B judge columns, shown only when some entry is scored by that judge type.
    function judgeColumns(entries: DtSheetEntry[], judges: JudgeCount): JudgeColumn[] {
        const scoring = scoringEntries(entries);
        const usesA = scoring.some(e => Object.keys(e.a).length > 0);
        const usesB = scoring.some(e => Object.keys(e.b).length > 0);
        return [
            ...(usesA ? Array.from({length: judges.dtA}, (_, i) => ({type: 'a' as const, judge: i + 1})) : []),
            ...(usesB ? Array.from({length: judges.dtB}, (_, i) => ({type: 'b' as const, judge: i + 1})) : []),
        ];
    }

    function columnLabel(column: JudgeColumn): string {
        return `Sędzia ${column.type.toUpperCase()}${column.judge}`;
    }
</script>

{#if entries.length > 0}
    {@const columns = parentColumns ?? judgeColumns(entries, judges)}
    {@const showNoElementColumn = parentShowNoElementColumn ?? scoringEntries(entries).some(e => e.scoring.noElementEnabled)}
    <div class="flex flex-col gap-3">
        {#if !nested}
            <div class="flex items-center gap-2.5">
                <div class="flex items-center justify-center size-8 rounded-lg bg-secondary/10">
                    <ClipboardListIcon class="size-4 text-secondary" />
                </div>
                <div>
                    <h2 class="text-lg font-semibold tracking-tight">Punktacja długoterminowa</h2>
                    <p class="text-xs text-muted-foreground">{entries.length} {declineWord('wpis', entries.length)}</p>
                </div>
            </div>
        {/if}
        <div class={nested ? "flex flex-col divide-y divide-border" : "rounded-xl border bg-card shadow-sm overflow-hidden divide-y divide-border"}>
            {#if !nested}
                <!-- Judge badges row aligned with selects. Hidden below `lg`,
                     where each field labels its own judge instead. -->
                <div class="hidden items-start gap-4 px-5 py-2.5 bg-muted/40 lg:flex">
                    <div class="flex-1 min-w-0"></div>
                    <div class="flex items-start gap-2 shrink-0">
                        {#each columns as column}
                            <div class="w-[5.5rem] flex flex-col gap-1 items-center">
                                <span class="text-[10px] leading-none invisible">Punkty</span>
                                <Badge variant="default" class="text-xs">{columnLabel(column)}</Badge>
                            </div>
                        {/each}
                        {#if showNoElementColumn}
                            <div class="w-[16rem] ml-2 pl-2 border-l border-border flex flex-col gap-1 items-center">
                                <span class="text-[10px] leading-none invisible">Punkty</span>
                                <span class="text-[10px] text-muted-foreground font-medium">Brak elementu</span>
                            </div>
                        {/if}
                    </div>
                </div>
            {/if}
            {#each entries as dtEntry, i (dtEntry.id)}
                <DtEntryRow
                    bind:dtEntry={entries[i]}
                    {columns}
                    {judges}
                    {isFo}
                    {nestingLevel}
                    entryIndex={i}
                    {showNoElementColumn}
                    {issues}
                />
            {/each}
        </div>
    </div>
{/if}
