<script lang="ts">
    import * as Card from '$lib/components/ui/card/index.js';
    import * as Collapsible from '$lib/components/ui/collapsible/index.js';
    import ChevronDownIcon from "@lucide/svelte/icons/chevron-down";
    import {dndzone} from 'svelte-dnd-action';
    import type {FormEntryType, FormData} from "./types";
    import {recalculateSortIndexes} from "./sortIndexUtils";
    import type {Snippet} from 'svelte';

    interface Props {
        title: string;
        entries: FormEntryType[];
        form: FormData;
        category: 'dtEntries' | 'styleEntries' | 'penaltyEntries';
        children: Snippet<[{ item: FormEntryType; index: number; items: FormEntryType[] }]>;
        addButtons: Snippet<[]>;
        /** Rendered below the entries, outside drag and drop. */
        footer?: Snippet<[]>;
    }

    let {title, entries, form = $bindable(), category, children, addButtons, footer}: Props = $props();
    let isOpen = $state(true);
    let items = $state(entries ?? []);

    $effect(() => {
        items = entries ?? [];
    });

    function handleSort(e: CustomEvent) {
        items = e.detail.items;
        form[category] = recalculateSortIndexes(items);
    }
</script>

<Collapsible.Root bind:open={isOpen}>
    <Card.Root class="gap-0 py-0">
        <Collapsible.Trigger class="flex w-full cursor-pointer items-center justify-between gap-2 rounded-xl px-4 py-4 text-left sm:px-6">
            <div class="flex items-baseline gap-2">
                <Card.Title class="text-base">{title}</Card.Title>
                <span class="text-xs text-muted-foreground tabular-nums">{items.length}</span>
            </div>
            <ChevronDownIcon class="size-4 text-muted-foreground transition-transform duration-200 {isOpen ? 'rotate-180' : ''}" />
        </Collapsible.Trigger>
        <Collapsible.Content>
            <Card.Content class="flex flex-col gap-3 border-t px-3 py-4 sm:px-6">
                <div
                    use:dndzone={{ items }}
                    onconsider={handleSort}
                    onfinalize={handleSort}
                    class="flex flex-col gap-2"
                >
                    {#each items as item, index (item.id ?? item)}
                        {@render children({ item, index, items })}
                    {/each}
                </div>
                {#if items.length === 0}
                    <p class="rounded-lg border border-dashed py-6 text-center text-sm text-muted-foreground">Brak wpisów</p>
                {/if}
                {@render footer?.()}
                <div class="flex flex-wrap gap-2">
                    {@render addButtons()}
                </div>
            </Card.Content>
        </Collapsible.Content>
    </Card.Root>
</Collapsible.Root>
