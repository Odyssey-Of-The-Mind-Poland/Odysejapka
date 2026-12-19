<script lang="ts">
    import {Button} from "$lib/components/ui/button";
    import PlusIcon from "@lucide/svelte/icons/plus";
    import FormCard from "./FormCard.svelte";
    import PenaltyFormEntry from "./PenaltyFormEntry.svelte";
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
                onRemove={items[index].penaltyType === 'OVERTIME' ? undefined : () => onRemoveEntry('penaltyEntries', index)}
        />
    {/snippet}
    {#snippet addButtons()}
        <Button variant="outline" size="sm" onclick={() => onAddEntry('penaltyEntries', 'PENALTY')}>
            <PlusIcon/>
            Karne
        </Button>
        <Button variant="outline" size="sm" onclick={() => onAddEntry('penaltyEntries', 'PENALTY', 'ZERO_BALSA')}>
            <PlusIcon/>
            Zero punktów za balsę
        </Button>
    {/snippet}
</FormCard>

