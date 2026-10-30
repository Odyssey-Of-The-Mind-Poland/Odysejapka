<script lang="ts">
    import {page} from "$app/state";
    import {goto} from "$app/navigation";
    import {activeTabId, citySectionOf, cityTabUrl, type NavTab} from "../navigation/sections";

    // Tabs of the current city-scoped section; defaults to all of them.
    let {tabs}: { tabs?: NavTab[] } = $props();

    let section = $derived(citySectionOf(page.route.id)!);
    let cityId = $derived(Number(page.params.cityId));
    let shown = $derived(tabs ?? section.tabs);
    let active = $derived(activeTabId(page.route.id));
</script>

<!-- Tabs fill a phone's width while they fit and scroll horizontally once
     they don't, rather than wrapping into a two-row block. -->
<div class="flex gap-1 overflow-x-auto rounded-lg bg-muted p-1 w-full sm:w-fit [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
    {#each shown as tab (tab.id)}
        <button
                class="flex flex-1 shrink-0 items-center justify-center gap-1.5 whitespace-nowrap rounded-md px-3 py-2 text-sm font-medium transition-colors sm:flex-none sm:py-1.5 {active === tab.id ? 'bg-background shadow-sm' : 'text-muted-foreground hover:text-foreground'}"
                onclick={() => goto(cityTabUrl(section, cityId, tab.id))}
        >
            {#if tab.icon}
                <tab.icon class="size-4"/>
            {/if}
            {tab.label}
        </button>
    {/each}
</div>
