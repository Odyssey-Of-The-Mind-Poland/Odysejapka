<script lang="ts">
    import * as Collapsible from '$lib/components/ui/collapsible/index.js';
    import {Button} from '$lib/components/ui/button';
    import Trash2Icon from '@lucide/svelte/icons/trash-2';
    import ChevronDownIcon from "@lucide/svelte/icons/chevron-down";
    import GripVerticalIcon from "@lucide/svelte/icons/grip-vertical";

    interface Props {
        index: string;
        name: string;
        /** Short type label shown next to the name, e.g. "Sekcja". */
        kind?: string;
        isOpen: boolean;
        onRemove?: () => void;
    }

    let {index, name, kind, isOpen, onRemove}: Props = $props();
</script>

<!-- The delete button sits next to the trigger, not inside it: a button
     cannot contain another button. -->
<div class="flex items-center gap-1 px-2 py-1.5">
    <GripVerticalIcon class="size-4 shrink-0 cursor-grab text-muted-foreground/60 active:cursor-grabbing"/>
    <Collapsible.Trigger
            class="flex min-w-0 flex-1 cursor-pointer items-center gap-2 rounded-md px-1.5 py-1 text-left transition-colors hover:bg-muted/50"
    >
        <span class="shrink-0 font-mono text-sm font-semibold tabular-nums text-muted-foreground">{index}.</span>
        <span class="truncate text-sm font-medium {name ? 'text-foreground' : 'italic text-muted-foreground'}">
            {name || 'Bez nazwy'}
        </span>
        {#if kind}
            <span class="shrink-0 rounded-full border px-2 py-0.5 text-[11px] leading-none text-muted-foreground">{kind}</span>
        {/if}
        <ChevronDownIcon
                class="ml-auto size-4 shrink-0 text-muted-foreground transition-transform duration-200 {isOpen ? 'rotate-180' : ''}"
        />
    </Collapsible.Trigger>
    {#if onRemove}
        <Button
                variant="ghost"
                size="icon-sm"
                onclick={onRemove}
                class="shrink-0 text-muted-foreground hover:bg-destructive/10 hover:text-destructive"
                title="Usuń wpis"
                aria-label="Usuń wpis"
        >
            <Trash2Icon class="size-4"/>
        </Button>
    {/if}
</div>
