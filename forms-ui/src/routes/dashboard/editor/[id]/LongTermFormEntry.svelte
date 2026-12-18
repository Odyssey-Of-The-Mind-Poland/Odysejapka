<script lang="ts">
    import * as Collapsible from '$lib/components/ui/collapsible/index.js';
    import type {FormEntryType} from "./types";
    import {formatSortIndex} from "./sortIndexUtils";
    import EntryCardHeader from "./EntryCardHeader.svelte";
    import ScoringTypeSelect from "./ScoringTypeSelect.svelte";
    import EntryNameInput from "./EntryNameInput.svelte";
    import SubjectiveRangeSelect from "./SubjectiveRangeSelect.svelte";
    import ObjectiveBucketSelect from "./ObjectiveBucketSelect.svelte";
    import JudgesSelect from "./JudgesSelect.svelte";
    import NoElementCheckbox from "./NoElementCheckbox.svelte";

    interface Props {
        entry: FormEntryType;
        onRemove?: () => void;
        parentIndex?: string;
    }

    let {entry = $bindable(), onRemove, parentIndex}: Props = $props();

    let isSubjective = $derived(entry.scoring?.scoringType === 'SUBJECTIVE');
    let isObjective = $derived(entry.scoring?.scoringType === 'OBJECTIVE');
    let displayIndex = $derived(formatSortIndex(entry, parentIndex));
    let isOpen = $state(true);
</script>

<Collapsible.Root bind:open={isOpen} class="rounded-lg border bg-card shadow-xs">
    <EntryCardHeader index={displayIndex} name={entry.name} kind="Kategoria" {isOpen} {onRemove}/>
    <Collapsible.Content>
        <div class="flex flex-col gap-4 border-t px-3 py-3">
            <div class="flex flex-col gap-4 sm:flex-row sm:items-end">
                {#if entry.scoring}
                    <ScoringTypeSelect bind:value={entry.scoring.scoringType}/>
                {/if}
                <EntryNameInput bind:value={entry.name} id={entry.id}/>
            </div>
            {#if entry.scoring}
                <div class="flex flex-col gap-4 sm:flex-row sm:flex-wrap sm:items-end">
                    {#if isSubjective}
                        <SubjectiveRangeSelect bind:scoring={entry.scoring}/>
                    {/if}
                    {#if isObjective}
                        <ObjectiveBucketSelect bind:scoring={entry.scoring}/>
                    {/if}
                    <JudgesSelect bind:value={entry.scoring.judges}/>
                    <NoElementCheckbox bind:value={entry.scoring.noElementEnabled}/>
                </div>
            {/if}
        </div>
    </Collapsible.Content>
</Collapsible.Root>
