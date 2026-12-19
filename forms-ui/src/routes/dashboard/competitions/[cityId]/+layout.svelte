<script lang="ts">
    import {page} from "$app/state";
    import {goto} from "$app/navigation";
    import {currentUser} from "$lib/userStore";
    import {activeTabId, citySectionOf, cityTabUrl} from "../../navigation/sections";

    let {children} = $props();

    const SPONTANY = 'spontany';

    let section = $derived(citySectionOf(page.route.id)!);
    let cityId = $derived(Number(page.params.cityId));
    let onSpontany = $derived(activeTabId(page.route.id) === SPONTANY);
    let isSpontanJudge = $derived($currentUser?.roles.includes('SPONTAN') ?? false);

    // Spontan judges only ever work on spontany.
    $effect(() => {
        if (isSpontanJudge && !onSpontany) {
            goto(cityTabUrl(section, cityId, SPONTANY), {replaceState: true});
        }
    });
</script>

<div class="flex flex-col gap-4 h-full">
    {@render children()}
</div>
