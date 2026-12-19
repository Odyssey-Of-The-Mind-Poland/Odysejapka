<script lang="ts">
    import {declineWord} from "$lib/utils/polish-declension";
    import type { Issue, PenaltyEntry, PenaltySheetEntry } from "$lib/utils/form-results";
    import PenaltyEntryRow from "./PenaltyEntryRow.svelte";
    import OvertimePenaltyRow from "./OvertimePenaltyRow.svelte";
    import { Button } from "$lib/components/ui/button/index.js";
    import * as DropdownMenu from "$lib/components/ui/dropdown-menu/index.js";
    import TriangleAlertIcon from "@lucide/svelte/icons/triangle-alert";
    import PlusIcon from "@lucide/svelte/icons/plus";

    let { entries = $bindable(), available = [], issues = [], overtimePoints = null, overtimeStale = false }: {
        entries: PenaltySheetEntry[];
        available?: PenaltyEntry[];
        issues?: Issue[];
        overtimePoints?: number | null;
        overtimeStale?: boolean;
    } = $props();

    let count = $derived(entries.length + (overtimePoints !== null ? 1 : 0));

    // Zero balsa is a flag, adding it twice means nothing.
    let addable = $derived(
        [...available]
            .sort((a, b) => a.sortIndex - b.sortIndex)
            .filter((p) => p.penaltyType !== 'ZERO_BALSA' || !entries.some((e) => e.entry.id === p.id))
    );

    function add(entry: PenaltyEntry) {
        entries.push({
            id: crypto.randomUUID(),
            entry,
            points: entry.penaltyType === 'SINGLE' ? entry.penaltySingle?.value ?? null : null,
            zeroBalsa: entry.penaltyType === 'ZERO_BALSA',
            comment: null
        });
    }

    function remove(index: number) {
        entries.splice(index, 1);
    }
</script>

{#if available.length > 0 || count > 0}
    <div class="flex flex-col gap-3">
        <div class="flex items-center gap-2.5">
            <div class="flex items-center justify-center size-8 rounded-lg bg-destructive/10">
                <TriangleAlertIcon class="size-4 text-destructive" />
            </div>
            <div class="flex-1">
                <h2 class="text-lg font-semibold tracking-tight">Karne</h2>
                <p class="text-xs text-muted-foreground">{count} {declineWord('wpis', count)}</p>
            </div>
            {#if addable.length > 0}
                <DropdownMenu.Root>
                    <DropdownMenu.Trigger>
                        {#snippet child({props})}
                            <Button {...props} variant="outline" size="sm">
                                <PlusIcon class="size-4" />
                                Dodaj karne
                            </Button>
                        {/snippet}
                    </DropdownMenu.Trigger>
                    <DropdownMenu.Content align="end">
                        {#each addable as penalty (penalty.id)}
                            <DropdownMenu.Item onSelect={() => add(penalty)}>
                                {penalty.name}
                            </DropdownMenu.Item>
                        {/each}
                    </DropdownMenu.Content>
                </DropdownMenu.Root>
            {/if}
        </div>
        {#if count > 0}
            <div class="rounded-xl border bg-card shadow-sm overflow-hidden divide-y divide-border">
                {#each entries as penalty, i (penalty.id)}
                    <PenaltyEntryRow bind:penaltyEntry={entries[i]} number={i + 1} {issues} onRemove={() => remove(i)} />
                {/each}
                {#if overtimePoints !== null}
                    <OvertimePenaltyRow points={overtimePoints} number={entries.length + 1} stale={overtimeStale} />
                {/if}
            </div>
        {:else}
            <div class="rounded-xl border border-dashed p-6 text-center text-sm text-muted-foreground">
                Brak karnych
            </div>
        {/if}
    </div>
{/if}
