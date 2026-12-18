<script lang="ts">
    import * as Collapsible from '$lib/components/ui/collapsible/index.js';
    import type {FormEntryType} from "./types";
    import {formatSortIndex} from "./sortIndexUtils";
    import EntryCardHeader from "./EntryCardHeader.svelte";
    import StyleTypeSelect from "./StyleTypeSelect.svelte";
    import InputWithLabel from '$lib/components/form/InputWithLabel.svelte';

    interface Props {
        entry: FormEntryType;
        onRemove?: () => void;
        parentIndex?: string;
    }

    let {entry = $bindable(), onRemove, parentIndex}: Props = $props();

    let displayIndex = $derived(formatSortIndex(entry, parentIndex));
    let isOpen = $state(true);
    let isPredefined = $derived(entry.styleType === 'PREDEFINED');

    $effect(() => {
        if (entry.type === 'STYLE' && !entry.styleType) {
            entry.styleType = 'PREDEFINED';
        }
    });
</script>

<Collapsible.Root bind:open={isOpen} class="rounded-lg border bg-card shadow-xs">
    <EntryCardHeader
            index={displayIndex}
            name={isPredefined ? entry.name : 'Wolny wybór drużyny'}
            {isOpen}
            {onRemove}
    />
    <Collapsible.Content>
        <div class="flex flex-col gap-4 border-t px-3 py-3 sm:flex-row sm:flex-wrap sm:items-end">
            {#if entry.styleType}
                <StyleTypeSelect bind:value={entry.styleType}/>
            {/if}
            {#if isPredefined}
                <InputWithLabel
                    label="Nazwa kategorii"
                    bind:value={entry.name}
                    id={entry.id}
                    flexClass="flex-1 sm:min-w-56"
                />
            {/if}
            <!-- Fixed for every style entry, shown for reference only. -->
            <InputWithLabel label="Możliwe wartości punktowe" value="1–10" readonly tabindex={-1} flexClass="sm:w-48" class="bg-muted/50 text-muted-foreground"/>
            <InputWithLabel label="Dostęp do sędziów" value="Sędziowie stylu" readonly tabindex={-1} flexClass="sm:w-48" class="bg-muted/50 text-muted-foreground"/>
        </div>
    </Collapsible.Content>
</Collapsible.Root>
