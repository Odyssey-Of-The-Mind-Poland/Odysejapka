<script lang="ts">
    import * as Collapsible from '$lib/components/ui/collapsible/index.js';
    import type {FormEntryType, PenaltyType, RangeData, DiscreteData, SingleData} from "./types";
    import {formatSortIndex} from "./sortIndexUtils";
    import EntryCardHeader from "./EntryCardHeader.svelte";
    import EntryNameInput from "./EntryNameInput.svelte";
    import PenaltyTypeSelect from "./PenaltyTypeSelect.svelte";
    import PenaltyRangeEditor from "./PenaltyRangeEditor.svelte";
    import PenaltyDiscreteEditor from "./PenaltyDiscreteEditor.svelte";
    import PenaltySingleEditor from "./PenaltySingleEditor.svelte";

    interface Props {
        entry: FormEntryType;
        onRemove?: () => void;
        parentIndex?: string;
    }

    let {entry = $bindable(), onRemove, parentIndex}: Props = $props();

    let displayIndex = $derived(formatSortIndex(entry, parentIndex));
    let isOpen = $state(true);

    if (entry.type === 'PENALTY' && !entry.penaltyType && !entry.penaltyRange && !entry.penaltyDiscrete && !entry.penaltySingle) {
        entry.penaltyType = 'SINGLE';
        entry.penaltySingle = { value: 0 };
    }

    function getCurrentType(): PenaltyType {
        if (entry.penaltyType) return entry.penaltyType;
        if (entry.penaltyRange) return 'RANGE';
        if (entry.penaltyDiscrete) return 'DISCRETE';
        return 'SINGLE';
    }

    let currentType = $derived(getCurrentType());

    function setPenaltyType(nextType: PenaltyType) {
        if (nextType === getCurrentType()) return;

        entry.penaltyRange = null;
        entry.penaltyDiscrete = null;
        entry.penaltySingle = null;
        entry.penaltyType = nextType;

        switch (nextType) {
            case 'RANGE':
                entry.penaltyRange = { min: 0, max: 10 };
                break;
            case 'DISCRETE':
                entry.penaltyDiscrete = { values: [0] };
                break;
            case 'SINGLE':
                entry.penaltySingle = { value: 0 };
                break;
            case 'ZERO_BALSA':
                break;
        }
    }

    function handleRangeChange(data: RangeData) {
        entry.penaltyRange = data;
    }

    function handleDiscreteChange(data: DiscreteData) {
        entry.penaltyDiscrete = data;
    }

    function handleSingleChange(data: SingleData) {
        entry.penaltySingle = data;
    }

</script>

<Collapsible.Root bind:open={isOpen} class="rounded-lg border bg-card shadow-xs">
    <EntryCardHeader index={displayIndex} name={entry.name} {isOpen} {onRemove}/>
    <Collapsible.Content>
        <div class="flex flex-col gap-4 border-t px-3 py-3 lg:flex-row lg:items-end">
            <EntryNameInput bind:value={entry.name} id={entry.id}/>
            <PenaltyTypeSelect
                value={currentType}
                onValueChange={setPenaltyType}
            />
            {#if entry.penaltyType === 'ZERO_BALSA'}
                <!-- Zero punktów za balsę - no additional data needed -->
            {:else if entry.penaltyRange}
                <PenaltyRangeEditor
                    value={entry.penaltyRange}
                    onValueChange={handleRangeChange}
                />
            {:else if entry.penaltyDiscrete}
                <PenaltyDiscreteEditor
                    value={entry.penaltyDiscrete}
                    onValueChange={handleDiscreteChange}
                />
            {:else if entry.penaltySingle}
                <PenaltySingleEditor
                    value={entry.penaltySingle}
                    onValueChange={handleSingleChange}
                />
            {/if}
        </div>
    </Collapsible.Content>
</Collapsible.Root>
