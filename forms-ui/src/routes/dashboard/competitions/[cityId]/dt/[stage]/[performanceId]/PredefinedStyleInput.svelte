<script lang="ts">
    import PointsCombobox from "./PointsCombobox.svelte";

    let {value = $bindable(), disabled = false, navColumn}: {
        navColumn?: string;
        value?: number | string | null;
        disabled?: boolean;
    } = $props();

    const options = Array.from({ length: 10 }, (_, i) => i + 1);
</script>

<PointsCombobox options={options} bind:value {disabled} label="Punkty" placeholder="Punkty" {navColumn}/>
