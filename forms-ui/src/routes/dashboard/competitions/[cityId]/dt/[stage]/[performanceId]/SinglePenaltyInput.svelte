<script lang="ts">
    import PointsCombobox from "./PointsCombobox.svelte";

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

<PointsCombobox options={options} bind:value {disabled} label="Wartość" placeholder="Wybierz"/>
