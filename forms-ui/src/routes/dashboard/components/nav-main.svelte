<script lang="ts">
    import * as Sidebar from "$lib/registry/ui/sidebar";
    import * as Collapsible from "$lib/components/ui/collapsible";
    import {currentUser} from "$lib/userStore";
    import {selectedCity} from "$lib/cityStore";
    import {page} from "$app/state";
    import {activeTabId, cityTabUrl, type NavItem} from "../navigation/sections";
    import {hasAnyRole} from "../navigation/trail";
    import IconChevronRight from "@tabler/icons-svelte/icons/chevron-right";
    import type {Snippet} from "svelte";

    let {items, label, header}: { items: NavItem[]; label: string; header?: Snippet } = $props();

    let city = $derived($selectedCity);
    let visibleItems = $derived(items.filter((item) => hasAnyRole(item.requiredRoles, $currentUser?.roles)));

    function isItemActive(item: NavItem): boolean {
        return page.url.pathname.startsWith(item.url);
    }

    function isTabActive(item: NavItem, tabId: string): boolean {
        return isItemActive(item) && activeTabId(page.route.id) === tabId;
    }
</script>

{#if visibleItems.length > 0}
    <Sidebar.Group>
        <Sidebar.GroupLabel>{label}</Sidebar.GroupLabel>
        <Sidebar.GroupContent>
            {@render header?.()}
            <Sidebar.Menu>
                {#each visibleItems as item (item.title)}
                    {#if item.needsCity && city}
                        <Collapsible.Root open={isItemActive(item)} class="group/collapsible">
                            <Sidebar.MenuItem>
                                <Collapsible.Trigger>
                                    {#snippet child({props})}
                                        <Sidebar.MenuButton tooltipContent={item.title} {...props}>
                                            <item.icon/>
                                            <span>{item.title}</span>
                                            <IconChevronRight
                                                class="ml-auto size-4 transition-transform duration-200 group-data-[state=open]/collapsible:rotate-90"
                                            />
                                        </Sidebar.MenuButton>
                                    {/snippet}
                                </Collapsible.Trigger>
                                <Collapsible.Content>
                                    <Sidebar.MenuSub>
                                        {#each item.tabs as tab (tab.id)}
                                            <Sidebar.MenuSubItem>
                                                <Sidebar.MenuSubButton isActive={isTabActive(item, tab.id)}>
                                                    {#snippet child({props})}
                                                        <a href={cityTabUrl(item, city.id, tab.id)} {...props}>
                                                            <span>{tab.label}</span>
                                                        </a>
                                                    {/snippet}
                                                </Sidebar.MenuSubButton>
                                            </Sidebar.MenuSubItem>
                                        {/each}
                                    </Sidebar.MenuSub>
                                </Collapsible.Content>
                            </Sidebar.MenuItem>
                        </Collapsible.Root>
                    {:else}
                        <Sidebar.MenuItem>
                            <Sidebar.MenuButton tooltipContent={item.title} isActive={isItemActive(item)}>
                                {#snippet child({props})}
                                    <a href={item.url} {...props}>
                                        <item.icon/>
                                        <span>{item.title}</span>
                                    </a>
                                {/snippet}
                            </Sidebar.MenuButton>
                        </Sidebar.MenuItem>
                    {/if}
                {/each}
            </Sidebar.Menu>
        </Sidebar.GroupContent>
    </Sidebar.Group>
{/if}
