<script lang="ts">
    import {onMount} from "svelte";
    import {goto} from "$app/navigation";
    import {DASHBOARD_HOME} from "./navigation/sections";

    onMount(() => {
        goto(DASHBOARD_HOME);
    })
</script>
