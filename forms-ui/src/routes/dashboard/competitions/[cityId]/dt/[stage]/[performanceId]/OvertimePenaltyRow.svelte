<script lang="ts">
    let {points, number, name, stale = false}: {
        /** As computed by the backend from the saved performance time. */
        points: number | string | null;
        number: number;
        name: string;
        /** The performance time was changed since the last save. */
        stale?: boolean;
    } = $props();
</script>

<div class="flex flex-col gap-3 px-3 py-3 lg:flex-row lg:items-center lg:gap-4 lg:px-5">
    <div class="min-w-0 lg:flex-1">
        <div class="flex items-start gap-2">
            <span class="text-xs text-muted-foreground font-mono tabular-nums shrink-0 pt-0.5">{number}.</span>
            <div class="flex flex-col gap-0.5">
                <span class="text-sm font-medium text-foreground">{name}</span>
            </div>
        </div>
    </div>

    <div class="flex flex-col gap-1 lg:shrink-0">
        <span class="text-[10px] text-muted-foreground leading-none">Wartość</span>
        <div class="flex items-center gap-3">
            <div class="flex h-10 w-full items-center rounded-md border bg-muted/50 px-3 text-sm tabular-nums text-muted-foreground md:h-9 lg:h-8 lg:w-22">
                {points}
            </div>
            {#if stale}
                <span class="text-xs text-muted-foreground">Przeliczy się po zapisie</span>
            {/if}
        </div>
    </div>
</div>
