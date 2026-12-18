<script lang="ts">
    import * as Select from '$lib/components/ui/select/index.js';
    import {createOdysejaQuery} from "$lib/queries";
    import type {ScoringData} from "./types";
    import SelectWithLabel from '$lib/components/form/SelectWithLabel.svelte';
    import InputWithLabel from '$lib/components/form/InputWithLabel.svelte';

    interface Props {
        scoring: ScoringData;
    }

    type SubjectiveRange = {
        name: string;
        displayName: string;
        foDisplay: string;
        frDisplay: string;
    };

    let {scoring = $bindable()}: Props = $props();

    let rangesQuery = createOdysejaQuery<SubjectiveRange[]>({
        queryKey: ['subjective-ranges'],
        path: '/api/v1/form/subjective-ranges',
    });

    let selectedRange = $derived.by(() => {
        if (!scoring.subjectiveRange || !rangesQuery.data) return null;
        return rangesQuery.data.find(r => r.name === scoring.subjectiveRange) || null;
    });
</script>

{#if rangesQuery.data && scoring}
    <div class="flex min-w-0 flex-1 flex-col gap-4 sm:flex-row sm:items-end">
        <SelectWithLabel
            label="Zakres"
            bind:value={scoring.subjectiveRange}
            flexClass="flex-1 sm:min-w-56"
            triggerContent={() => selectedRange?.displayName || "Wybierz zakres"}
        >
            <Select.Group>
                {#each rangesQuery.data as range}
                    <Select.Item value={range.name} label={range.displayName}>
                        {range.displayName}
                    </Select.Item>
                {/each}
            </Select.Group>
        </SelectWithLabel>
        {#if selectedRange}
            <!-- Derived from the range, shown for reference only. -->
            <InputWithLabel label="FR" value={selectedRange.frDisplay} readonly tabindex={-1} flexClass="sm:w-40" class="bg-muted/50 text-muted-foreground"/>
            <InputWithLabel label="FO" value={selectedRange.foDisplay} readonly tabindex={-1} flexClass="sm:w-40" class="bg-muted/50 text-muted-foreground"/>
        {/if}
    </div>
{/if}
