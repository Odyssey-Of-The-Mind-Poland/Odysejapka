<script lang="ts">
    import PointsSelect from "./PointsSelect.svelte";

    let {value = $bindable(), values, disabled = false}: {
        value?: number | string | null;
        values: number[];
        disabled?: boolean;
    } = $props();

    // Always include 0, remove duplicates and sort
    const allValues = $derived.by(() => {
        return [...new Set([0, ...values])].sort((a, b) => a - b);
    });
</script>

<PointsSelect options={allValues} bind:value {disabled} label="Wartość" placeholder="Wybierz"/>
