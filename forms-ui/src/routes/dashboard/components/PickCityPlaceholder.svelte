<script lang="ts">
    import {page} from "$app/state";
    import {citySectionOf} from "../navigation/sections";

    // Shown on a city-scoped section root until a city is picked.
    let Icon = $derived(citySectionOf(page.route.id)?.icon);
</script>

<div class="flex flex-col items-center justify-center py-16 gap-3">
    {#if Icon}
        <div class="flex items-center justify-center size-12 rounded-lg bg-muted">
            <Icon class="size-6 text-muted-foreground"/>
        </div>
    {/if}
    <p class="text-muted-foreground font-medium">Wybierz miasto z panelu bocznego</p>
</div>
