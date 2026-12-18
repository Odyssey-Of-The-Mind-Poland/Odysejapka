<script lang="ts">
    import * as Collapsible from '$lib/components/ui/collapsible/index.js';
    import {Button} from '$lib/components/ui/button';
    import PlusIcon from '@lucide/svelte/icons/plus';
    import {dndzone} from 'svelte-dnd-action';
    import type {FormEntryType} from "./types";
    import {defaultEntry} from "./types";
    import {recalculateSortIndexes, formatSortIndex} from "./sortIndexUtils";
    import EntryCardHeader from "./EntryCardHeader.svelte";
    import EntryNameInput from "./EntryNameInput.svelte";
    import EntryTypeSelect from "./EntryTypeSelect.svelte";
    import LongTermFormEntry from "./LongTermFormEntry.svelte";
    import SectionFormEntrySelf from "./SectionFormEntry.svelte";

    interface Props {
        entry: FormEntryType;
        onRemove?: () => void;
        parentIndex?: string;
    }

    let {entry = $bindable(), onRemove, parentIndex}: Props = $props();

    let displayIndex = $derived(formatSortIndex(entry, parentIndex));
    let isOpen = $state(true);
    let nestedItems = $state(entry.entries ?? []);

    $effect(() => {
        nestedItems = entry.entries ?? [];
    });

    function addNestedEntry(type: 'SCORING' | 'SECTION') {
        const newEntry = defaultEntry(type);
        entry.entries = recalculateSortIndexes([...(entry.entries || []), newEntry]);
    }

    function removeNestedEntry(index: number) {
        entry.entries = recalculateSortIndexes(entry.entries.filter((_, i) => i !== index));
    }

    function handleNestedSort(e: CustomEvent) {
        nestedItems = e.detail.items;
        entry.entries = recalculateSortIndexes(nestedItems);
    }
</script>

<Collapsible.Root bind:open={isOpen} class="rounded-lg border bg-card shadow-xs">
    <EntryCardHeader
            index={displayIndex}
            name={entry.name}
            kind={entry.type === 'SCORING_GROUP' ? 'Grupa punktowa' : 'Sekcja'}
            {isOpen}
            {onRemove}
    />
    <Collapsible.Content>
        <div class="flex flex-col gap-4 border-t px-3 py-3">
            <div class="flex flex-col gap-4 sm:flex-row sm:items-end">
                <EntryTypeSelect bind:value={entry.type}/>
                <EntryNameInput bind:value={entry.name} id={entry.id}/>
            </div>
            <div class="flex flex-col gap-2 border-l-2 border-primary/20 pl-3 sm:pl-4">
                <div
                    use:dndzone={{ items: nestedItems }}
                    onconsider={handleNestedSort}
                    onfinalize={handleNestedSort}
                    class="flex flex-col gap-2"
                >
                    {#each nestedItems as nestedEntry, index (nestedEntry.id ?? nestedEntry)}
                        {#if nestedEntry.type === 'SCORING'}
                            <LongTermFormEntry
                                    bind:entry={nestedItems[index]}
                                    onRemove={() => removeNestedEntry(index)}
                                    parentIndex={displayIndex}
                            />
                        {:else if nestedEntry.type === 'SECTION' || nestedEntry.type === 'SCORING_GROUP'}
                            <SectionFormEntrySelf
                                    bind:entry={nestedItems[index]}
                                    onRemove={() => removeNestedEntry(index)}
                                    parentIndex={displayIndex}
                            />
                        {/if}
                    {/each}
                </div>
                <!-- Outside the dnd zone, which treats every child as a draggable item. -->
                <div class="flex flex-wrap gap-2">
                    <Button variant="outline" size="sm" onclick={() => addNestedEntry('SCORING')}>
                        <PlusIcon/>
                        Kategoria
                    </Button>
                    <Button variant="outline" size="sm" onclick={() => addNestedEntry('SECTION')}>
                        <PlusIcon/>
                        Sekcja
                    </Button>
                </div>
            </div>
        </div>
    </Collapsible.Content>
</Collapsible.Root>
