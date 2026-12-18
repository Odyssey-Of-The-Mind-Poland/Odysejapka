<script lang="ts">
    import PointsSelect from "./PointsSelect.svelte";

    let {value = $bindable(), singleValue, disabled = false}: {
        value?: number | string | null;
        singleValue: number;
        disabled?: boolean;
    } = $props();

    // Always include 0, remove duplicates and sort
    const options = $derived.by(() => {
        return [...new Set([0, singleValue])].sort((a, b) => a - b);
    });
</script>

<PointsSelect options={options} bind:value {disabled} label="Wartość" placeholder="Wybierz"/>
