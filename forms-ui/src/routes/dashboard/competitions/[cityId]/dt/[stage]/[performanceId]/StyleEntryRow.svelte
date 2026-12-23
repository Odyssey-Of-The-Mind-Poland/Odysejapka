<script lang="ts">
    import {issuesOf, type Issue, type StyleSheetEntry} from "$lib/utils/form-results";
    import PredefinedStyleInput from "./PredefinedStyleInput.svelte";
    import FreeTeamChoiceInput from "./FreeTeamChoiceInput.svelte";
    import StyleNameInput from "./StyleNameInput.svelte";
    import CircleAlertIcon from "@lucide/svelte/icons/circle-alert";

    let {
        styleEntry = $bindable(),
        judgeColumns,
        issues = [],
    }: {
        styleEntry: StyleSheetEntry;
        judgeColumns: number[];
        issues?: Issue[];
    } = $props();

    let entryErrors = $derived(issuesOf(issues, styleEntry.entry.id, 'ERROR'));
    let entryMissing = $derived(issuesOf(issues, styleEntry.entry.id, 'MISSING'));
</script>

<div id="field-entry-{styleEntry.entry.id}" data-missing={entryMissing.length > 0 ? 'blank' : undefined} class="flex flex-col gap-3 px-3 py-3 transition-colors hover:bg-muted/30 group lg:flex-row lg:items-center lg:gap-4 lg:px-5 {entryErrors.length > 0 ? 'border-l-3 border-l-destructive bg-destructive/5' : entryMissing.length > 0 ? 'border-l-3 border-l-blue-500' : ''}">
    <div class="min-w-0 lg:flex-1">
        <div class="flex items-start gap-2">
            <span class="text-xs text-muted-foreground font-mono tabular-nums shrink-0 pt-0.5">
                {styleEntry.entry.sortIndex + 1}.
            </span>
            <div class="flex flex-col gap-1">
                <span class="text-sm font-medium text-foreground">{styleEntry.entry.name}</span>
                {#if styleEntry.entry.styleType === 'FREE_TEAM_CHOICE'}
                    <StyleNameInput bind:value={styleEntry.styleName} />
                {/if}
                {#each entryMissing as missing}
                    <span class="text-xs text-blue-600 dark:text-blue-400">{missing.message}</span>
                {/each}
                {#each entryErrors as error}
                    <div class="flex items-center gap-1">
                        <CircleAlertIcon class="size-3 text-destructive shrink-0" />
                        <span class="text-xs text-destructive">{error.message}</span>
                    </div>
                {/each}
            </div>
        </div>
    </div>

    <div class="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:flex lg:items-center lg:gap-4 lg:shrink-0">
        {#each judgeColumns as judge}
            {#if styleEntry.entry.styleType === 'PREDEFINED'}
                <PredefinedStyleInput bind:value={styleEntry.scores[judge]} navColumn={`style${judge}`} />
            {:else}
                <FreeTeamChoiceInput bind:value={styleEntry.scores[judge]} navColumn={`style${judge}`} />
            {/if}
        {/each}
    </div>
</div>
