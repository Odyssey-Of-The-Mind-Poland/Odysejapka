<script lang="ts">
    import {declineWord} from "$lib/utils/polish-declension";
    import type { Issue, PenaltySheetEntry } from "$lib/utils/form-results";
    import PenaltyEntryRow from "./PenaltyEntryRow.svelte";
    import OvertimePenaltyRow from "./OvertimePenaltyRow.svelte";
    import TriangleAlertIcon from "@lucide/svelte/icons/triangle-alert";

    const { entries = $bindable(), issues = [], overtimePoints = null, overtimeStale = false }: {
        entries: PenaltySheetEntry[];
        issues?: Issue[];
        overtimePoints?: number | null;
        overtimeStale?: boolean;
    } = $props();

    let count = $derived(entries.length + (overtimePoints !== null ? 1 : 0));
</script>

{#if count > 0}
    <div class="flex flex-col gap-3">
        <div class="flex items-center gap-2.5">
            <div class="flex items-center justify-center size-8 rounded-lg bg-destructive/10">
                <TriangleAlertIcon class="size-4 text-destructive" />
            </div>
            <div>
                <h2 class="text-lg font-semibold tracking-tight">Karne</h2>
                <p class="text-xs text-muted-foreground">{count} {declineWord('wpis', count)}</p>
            </div>
        </div>
        <div class="rounded-xl border bg-card shadow-sm overflow-hidden divide-y divide-border">
            {#each entries as penaltyEntry, i (penaltyEntry.entry.id)}
                <PenaltyEntryRow bind:penaltyEntry={entries[i]} {issues} />
            {/each}
            {#if overtimePoints !== null}
                <OvertimePenaltyRow points={overtimePoints} number={entries.length + 1} stale={overtimeStale} />
            {/if}
        </div>
    </div>
{/if}
