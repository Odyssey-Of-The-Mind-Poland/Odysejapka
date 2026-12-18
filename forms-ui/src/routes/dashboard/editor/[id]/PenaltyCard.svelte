<script lang="ts">
    import {Button} from "$lib/components/ui/button";
    import FormCard from "./FormCard.svelte";
    import PenaltyFormEntry from "./PenaltyFormEntry.svelte";
    import PenaltyOvertimeEditor from "./PenaltyOvertimeEditor.svelte";
    import type {FormEntryType, FormData, PenaltyType} from "./types";

    interface Props {
        title: string;
        entries: FormEntryType[];
        form: FormData;
        onAddEntry: (category: 'penaltyEntries', type: 'PENALTY', penaltyType?: PenaltyType) => void;
        onRemoveEntry: (category: 'penaltyEntries', index: number) => void;
    }

    let {title, entries, form = $bindable(), onAddEntry, onRemoveEntry}: Props = $props();
</script>

<FormCard {title} {entries} bind:form category="penaltyEntries">
    {#snippet children({ item, index, items })}
        <PenaltyFormEntry
                bind:entry={items[index]}
                onRemove={() => onRemoveEntry('penaltyEntries', index)}
        />
    {/snippet}
    {#snippet footer()}
        {#if form.overtime}
            <div class="flex flex-col gap-2 rounded-lg border bg-muted/30 p-3">
                <span class="text-sm font-semibold text-gray-700">Przekroczenie regulaminowego czasu</span>
                <PenaltyOvertimeEditor
                        value={form.overtime}
                        onValueChange={(data) => form.overtime = data}
                />
                <span class="text-xs text-muted-foreground">
                    Liczone automatycznie z czasu trwania występu ponad 8:00, maksymalnie 30 pkt. Tylko problemy humanistyczne.
                </span>
            </div>
        {/if}
    {/snippet}
    {#snippet addButtons()}
        <Button variant="outline" onclick={() => onAddEntry('penaltyEntries', 'PENALTY')}>
            Dodaj Karne
        </Button>
        <Button variant="outline" onclick={() => onAddEntry('penaltyEntries', 'PENALTY', 'ZERO_BALSA')}>
            Dodaj Zero punktów za balsę
        </Button>
    {/snippet}
</FormCard>

