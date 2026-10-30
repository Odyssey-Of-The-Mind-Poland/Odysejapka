<script lang="ts">
    import {page} from "$app/state";
    import {goto} from "$app/navigation";
    import {Button} from "$lib/components/ui/button/index.js";
    import RequirePermission from "$lib/components/RequirePermission.svelte";
    import GenerateResultsDialog from "./GenerateResultsDialog.svelte";
    import SectionTabs from "../../components/SectionTabs.svelte";
    import {currentUser} from "$lib/userStore";
    import {activeTabId, citySectionOf, cityTabUrl, sectionItem} from "../../navigation/sections";

    let {children} = $props();

    const SPONTANY = 'spontany';
    const FORM_EDITOR = sectionItem('editor');
    const SPONTAN_EDITOR = sectionItem('spontan-editor');

    let section = $derived(citySectionOf(page.route.id)!);
    let cityId = $derived(Number(page.params.cityId));
    let onSpontany = $derived(activeTabId(page.route.id) === SPONTANY);
    let editor = $derived(onSpontany ? SPONTAN_EDITOR : FORM_EDITOR);
    let isSpontanJudge = $derived($currentUser?.roles.includes('SPONTAN') ?? false);
    let tabs = $derived(isSpontanJudge ? section.tabs.filter((tab) => tab.id === SPONTANY) : section.tabs);

    // Spontan judges only ever work on spontany.
    $effect(() => {
        if (isSpontanJudge && !onSpontany) {
            goto(cityTabUrl(section, cityId, SPONTANY), {replaceState: true});
        }
    });
</script>

<div class="flex flex-col gap-4 h-full">
    <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <SectionTabs {tabs}/>
        <!-- RequirePermission renders no wrapper, so these target the buttons themselves. -->
        <div class="flex items-center gap-2 [&>*]:flex-1 sm:[&>*]:flex-none">
            <RequirePermission role="ADMINISTRATOR">
                <Button variant="outline" size="sm" onclick={() => goto(editor.url)}>
                    <editor.icon class="size-4 mr-1.5"/>
                    {editor.title}
                </Button>
                <GenerateResultsDialog {cityId}/>
            </RequirePermission>
        </div>
    </div>

    {@render children()}
</div>
