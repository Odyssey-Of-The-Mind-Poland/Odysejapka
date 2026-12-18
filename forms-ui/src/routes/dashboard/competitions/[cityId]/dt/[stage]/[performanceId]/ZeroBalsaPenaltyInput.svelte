<script lang="ts">
    import { Checkbox } from "$lib/components/ui/checkbox/index.js";

    let {checked = $bindable(), disabled = false}: {
        checked?: boolean;
        disabled?: boolean;
    } = $props();
</script>

<div class="flex flex-col gap-1">
    <span class="text-[10px] text-muted-foreground leading-none">Wartość</span>
    <div class="w-full h-10 flex items-center justify-center md:h-9 lg:w-[5.5rem] lg:h-8">
        <Checkbox bind:checked disabled={disabled} />
    </div>
</div>
