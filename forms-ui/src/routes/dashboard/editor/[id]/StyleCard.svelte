<script lang="ts">
    import {Button} from "$lib/components/ui/button";
    import PlusIcon from "@lucide/svelte/icons/plus";
    import FormCard from "./FormCard.svelte";
    import StyleFormEntry from "./StyleFormEntry.svelte";
    import type {FormEntryType, FormData} from "./types";

    interface Props {
        title: string;
        entries: FormEntryType[];
        form: FormData;
        onAddEntry: (category: 'styleEntries', type: 'STYLE') => void;
        onRemoveEntry: (category: 'styleEntries', index: number) => void;
    }

    let {title, entries, form = $bindable(), onAddEntry, onRemoveEntry}: Props = $props();
</script>

<FormCard {title} {entries} bind:form category="styleEntries">
    {#snippet children({ item, index, items })}
        <StyleFormEntry
                bind:entry={items[index]}
                onRemove={() => onRemoveEntry('styleEntries', index)}
        />
    {/snippet}
    {#snippet addButtons()}
        <Button variant="outline" size="sm" onclick={() => onAddEntry('styleEntries', 'STYLE')}>
            <PlusIcon/>
            Styl
        </Button>
    {/snippet}
</FormCard>

