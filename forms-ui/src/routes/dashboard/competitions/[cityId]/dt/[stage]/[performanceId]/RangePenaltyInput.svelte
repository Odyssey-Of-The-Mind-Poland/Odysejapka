<script lang="ts">
    import PointsSelect from "./PointsSelect.svelte";

    let {value = $bindable(), min, max, disabled = false}: {
        value?: number | string | null;
        min: number;
        max: number;
        disabled?: boolean;
    } = $props();

    const options = $derived.by(() => {
        const rangeOptions = Array.from({ length: Math.floor(max - min) + 1 }, (_, i) => min + i);
        // Always include 0, remove duplicates and sort
        const allOptions = [...new Set([0, ...rangeOptions])].sort((a, b) => a - b);
        return allOptions;
    });
</script>

<PointsSelect options={options} bind:value {disabled} label="Wartość" placeholder="Wybierz"/>
