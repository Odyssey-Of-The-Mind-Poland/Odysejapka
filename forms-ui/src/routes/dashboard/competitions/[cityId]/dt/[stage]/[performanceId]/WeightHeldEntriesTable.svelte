<script lang="ts">
    import type { Issue, WeightHeld } from "$lib/utils/form-results";
    import WeightHeldEntryRow from "./WeightHeldEntryRow.svelte";
    import WeightIcon from "@lucide/svelte/icons/weight";

    let { weightHeld = $bindable(), issues = [] }: {
        weightHeld: WeightHeld;
        issues?: Issue[];
    } = $props();
</script>

<div class="flex flex-col gap-3">
    <div class="flex items-center gap-2.5">
        <div class="flex items-center justify-center size-8 rounded-lg bg-amber-500/10">
            <WeightIcon class="size-4 text-amber-600" />
        </div>
        <div>
            <h2 class="text-lg font-semibold tracking-tight">Utrzymany ciężar</h2>
        </div>
    </div>
    <div class="rounded-xl border bg-card shadow-sm overflow-hidden">
        <WeightHeldEntryRow bind:weightHeld {issues} />
    </div>
</div>
