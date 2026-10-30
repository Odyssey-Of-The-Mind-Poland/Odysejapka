<script lang="ts">
    import SectionTabs from "../../components/SectionTabs.svelte";

    let {children} = $props();
</script>

<div class="flex flex-col gap-4 h-full">
    <SectionTabs/>
    {@render children()}
</div>
