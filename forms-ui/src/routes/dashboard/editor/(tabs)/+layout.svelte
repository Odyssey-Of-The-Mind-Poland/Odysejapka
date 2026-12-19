<script lang="ts">
    import {page} from "$app/state";

    let {children} = $props();

    const tabs = [
        {url: '/dashboard/editor', label: 'Formularze'},
        {url: '/dashboard/editor/judge-teams', label: 'Zespoły sędziowskie'},
    ];
</script>

<div class="flex flex-col gap-4">
    <div class="flex gap-1 overflow-x-auto rounded-lg bg-muted p-1 w-full sm:w-fit [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
        {#each tabs as tab (tab.url)}
            <a
                    href={tab.url}
                    class="flex flex-1 shrink-0 items-center justify-center whitespace-nowrap rounded-md px-3 py-2 text-sm font-medium transition-colors sm:flex-none sm:py-1.5 {page.url.pathname === tab.url ? 'bg-background shadow-sm' : 'text-muted-foreground hover:text-foreground'}"
            >
                {tab.label}
            </a>
        {/each}
    </div>

    {@render children()}
</div>
