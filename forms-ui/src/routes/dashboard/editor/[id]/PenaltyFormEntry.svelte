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
    import PenaltyOvertimeEditor from "./PenaltyOvertimeEditor.svelte";
    import type {OvertimeData} from "./types";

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
            case 'OVERTIME':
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

    function handleOvertimeChange(data: OvertimeData) {
        entry.penaltyOvertime = data;
    }

</script>

<Collapsible.Root bind:open={isOpen} class="rounded-lg border bg-card shadow-xs">
    <EntryCardHeader index={displayIndex} name={entry.name} {isOpen} {onRemove}/>
    <Collapsible.Content>
        <div class="flex flex-col gap-2 border-t px-3 py-3">
            <div class="flex flex-col gap-4 lg:flex-row lg:items-end">
                <EntryNameInput bind:value={entry.name} id={entry.id}/>
                <!-- Fixed width, so the type and value columns line up in every row whatever the type. -->
                <div class="flex flex-col gap-4 sm:flex-row sm:items-end lg:w-[29rem] lg:shrink-0">
                    {#if entry.penaltyType === 'OVERTIME'}
                        <!-- The type of the overtime penalty is fixed: it is computed from the performance time. -->
                        <div class="flex flex-col gap-1.5">
                            <span class="text-xs font-medium text-muted-foreground">Reguła</span>
                            <PenaltyOvertimeEditor
                                value={entry.penaltyOvertime}
                                onValueChange={handleOvertimeChange}
                            />
                        </div>
                    {:else}
                        <PenaltyTypeSelect
                            value={currentType}
                            onValueChange={setPenaltyType}
                        />
                    {/if}
                    {#if entry.penaltyType === 'ZERO_BALSA' || entry.penaltyType === 'OVERTIME'}
                        <!-- No additional data needed -->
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
            </div>
            {#if entry.penaltyType === 'OVERTIME'}
                <span class="text-xs text-muted-foreground">
                    Liczone automatycznie z czasu trwania występu ponad 8:00, maksymalnie 30 pkt. Tylko problemy humanistyczne.
                </span>
            {/if}
        </div>
    </Collapsible.Content>
</Collapsible.Root>
