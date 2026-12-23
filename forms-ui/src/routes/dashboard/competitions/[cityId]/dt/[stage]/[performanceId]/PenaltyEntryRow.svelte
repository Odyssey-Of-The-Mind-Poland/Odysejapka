<script lang="ts">
    import * as Input from "$lib/components/ui/input/index.js";
    import {penaltyIssuesOf, type Issue, type PenaltySheetEntry} from "$lib/utils/form-results";
    import RangePenaltyInput from "./RangePenaltyInput.svelte";
    import DiscretePenaltyInput from "./DiscretePenaltyInput.svelte";
    import SinglePenaltyInput from "./SinglePenaltyInput.svelte";
    import ZeroBalsaPenaltyInput from "./ZeroBalsaPenaltyInput.svelte";
    import CircleAlertIcon from "@lucide/svelte/icons/circle-alert";
    import TriangleAlertIcon from "@lucide/svelte/icons/triangle-alert";
    import TrashIcon from "@lucide/svelte/icons/trash-2";
    import { Button } from "$lib/components/ui/button/index.js";

    let {
        penaltyEntry = $bindable(),
        number,
        issues = [],
        onRemove,
    }: {
        penaltyEntry: PenaltySheetEntry;
        number: number;
        issues?: Issue[];
        onRemove: () => void;
    } = $props();

    let entryErrors = $derived(penaltyIssuesOf(issues, penaltyEntry.id, 'ERROR'));
    let hasError = $derived(entryErrors.length > 0);
    let entryMissing = $derived(penaltyIssuesOf(issues, penaltyEntry.id, 'MISSING'));

    let entryAnomalies = $derived(penaltyIssuesOf(issues, penaltyEntry.id, 'ANOMALY'));
    let hasAnomaly = $derived(entryAnomalies.length > 0);

    const isCommentEnabled = $derived.by(() => {
        if (penaltyEntry.entry.penaltyType === 'ZERO_BALSA') {
            return penaltyEntry.zeroBalsa === true;
        }
        const numValue = typeof penaltyEntry.points === 'number'
            ? penaltyEntry.points
            : (penaltyEntry.points ? Number(penaltyEntry.points) : 0);
        return numValue > 0;
    });

    const commentLength = $derived(penaltyEntry.comment?.length ?? 0);
    const maxCommentLength = 100;
</script>

<div id="field-penalty-{penaltyEntry.id}" data-missing={entryMissing.length > 0 ? 'blank' : undefined} class="flex flex-col gap-3 px-3 py-3 transition-colors hover:bg-muted/30 group lg:flex-row lg:items-center lg:gap-4 lg:px-5 {hasError ? 'border-l-3 border-l-destructive bg-destructive/5' : entryMissing.length > 0 ? 'border-l-3 border-l-blue-500' : hasAnomaly ? 'border-l-3 border-l-amber-500 bg-amber-500/5' : ''}">
    <!-- Left: Index + Name -->
    <div class="min-w-0 lg:flex-1">
        <div class="flex items-start gap-2">
            <span class="text-xs text-muted-foreground font-mono tabular-nums shrink-0 pt-0.5">
                {number}.
            </span>
            <div class="flex flex-col gap-0.5">
                <span class="text-sm font-medium text-foreground">
                    {penaltyEntry.entry.name}
                </span>
                {#each entryMissing as missing (missing.rule)}
                    <span class="text-xs text-blue-600 dark:text-blue-400">{missing.message}</span>
                {/each}
                {#each entryErrors as error (error.rule)}
                    <div class="flex items-center gap-1">
                        <CircleAlertIcon class="size-3 text-destructive shrink-0" />
                        <span class="text-xs text-destructive">{error.message}</span>
                    </div>
                {/each}
                {#each entryAnomalies as anomaly (anomaly.rule)}
                    <div class="flex items-center gap-1">
                        <TriangleAlertIcon class="size-3 text-amber-600 shrink-0" />
                        <span class="text-xs text-amber-600">{anomaly.message}</span>
                    </div>
                {/each}
            </div>
        </div>
    </div>

    <!-- Right: Value + Comment -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-start lg:shrink-0">
        <div>
            {#if penaltyEntry.entry.penaltyType === 'RANGE' && penaltyEntry.entry.penaltyRange}
                <RangePenaltyInput
                    bind:value={penaltyEntry.points}
                    min={penaltyEntry.entry.penaltyRange.min}
                    max={penaltyEntry.entry.penaltyRange.max}
                />
            {:else if penaltyEntry.entry.penaltyType === 'DISCRETE' && penaltyEntry.entry.penaltyDiscrete}
                <DiscretePenaltyInput
                    bind:value={penaltyEntry.points}
                    values={penaltyEntry.entry.penaltyDiscrete.values}
                />
            {:else if penaltyEntry.entry.penaltyType === 'SINGLE' && penaltyEntry.entry.penaltySingle}
                <SinglePenaltyInput
                    bind:value={penaltyEntry.points}
                    singleValue={penaltyEntry.entry.penaltySingle.value}
                />
            {:else if penaltyEntry.entry.penaltyType === 'ZERO_BALSA'}
                <ZeroBalsaPenaltyInput
                    bind:checked={penaltyEntry.zeroBalsa}
                />
            {/if}
        </div>

        <div class="flex flex-col gap-1 w-full sm:w-80">
            <span class="text-[10px] text-muted-foreground leading-none">Komentarz</span>
            <Input.Input
                type="text"
                bind:value={penaltyEntry.comment}
                class="w-full h-10 text-sm transition-colors md:h-9 lg:h-8"
                disabled={!isCommentEnabled}
                placeholder={isCommentEnabled ? "Komentarz..." : ""}
                maxlength={maxCommentLength}
            />
            {#if isCommentEnabled}
                <div class="text-[10px] text-muted-foreground text-right tabular-nums">
                    {commentLength}/{maxCommentLength}
                </div>
            {/if}
        </div>

        <Button variant="ghost" size="icon" class="self-end text-muted-foreground hover:text-destructive sm:self-start" aria-label="Usuń karne" onclick={onRemove}>
            <TrashIcon class="size-4" />
        </Button>
    </div>
</div>
