<script lang="ts">
    import {declineWord} from "$lib/utils/polish-declension";
    import type {Issue, StyleSheetEntry} from "$lib/utils/form-results";
    import StyleEntryRow from "./StyleEntryRow.svelte";
    import PaletteIcon from "@lucide/svelte/icons/palette";
    import {Badge} from "$lib/components/ui/badge/index.js";

    const {
        entries = $bindable(),
        judgeCount,
        issues = [],
    }: {
        entries: StyleSheetEntry[];
        judgeCount: number;
        issues?: Issue[];
    } = $props();

    let judgeColumns = $derived(Array.from({length: judgeCount}, (_, i) => i + 1));
</script>

{#if entries.length > 0}
    <div class="flex flex-col gap-3">
        <div class="flex items-center gap-2.5">
            <div class="flex items-center justify-center size-8 rounded-lg bg-primary/10">
                <PaletteIcon class="size-4 text-primary" />
            </div>
            <div>
                <h2 class="text-lg font-semibold tracking-tight">Styl</h2>
                <p class="text-xs text-muted-foreground">{entries.length} {declineWord('wpis', entries.length)}</p>
            </div>
        </div>
        <div class="rounded-xl border bg-card shadow-sm overflow-hidden divide-y divide-border">
            <!-- Judge badges row aligned with selects -->
            <div class="hidden items-center gap-4 px-5 py-2.5 bg-muted/40 lg:flex">
                <div class="flex-1 min-w-0"></div>
                <div class="flex items-center gap-4 shrink-0">
                    {#each judgeColumns as judge}
                        <div class="w-[5.5rem] flex justify-center">
                            <Badge variant="default" class="text-xs whitespace-nowrap">STYL {judge}</Badge>
                        </div>
                    {/each}
                </div>
            </div>
            {#each entries as styleEntry, i (styleEntry.entry.id)}
                <StyleEntryRow bind:styleEntry={entries[i]} {judgeColumns} {issues} />
            {/each}
        </div>
    </div>
{/if}
