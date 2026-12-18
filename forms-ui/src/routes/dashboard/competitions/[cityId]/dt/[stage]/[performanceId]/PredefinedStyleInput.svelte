<script lang="ts">
    import PointsSelect from "./PointsSelect.svelte";

    let {value = $bindable(), disabled = false}: {
        value?: number | string | null;
        disabled?: boolean;
    } = $props();

    const options = Array.from({ length: 10 }, (_, i) => i + 1);
</script>

<PointsSelect options={options} bind:value {disabled} label="Punkty" placeholder="Punkty"/>
