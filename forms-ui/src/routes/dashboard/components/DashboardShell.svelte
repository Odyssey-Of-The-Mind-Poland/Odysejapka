<script lang="ts">
    import type {Snippet} from 'svelte';
    import AppSidebar from './app-sidebar.svelte';
    import SiteHeader from './site-header.svelte';
    import * as Sidebar from '$lib/registry/ui/sidebar/index.js';
    import {goto} from '$app/navigation';
    import {page} from '$app/state';
    import {onMount} from 'svelte';
    import {currentUser, type CurrentUser} from '$lib/userStore';
    import {apiFetch} from '$lib/api';
    import {canAccess} from '../navigation/trail';
    import {DASHBOARD_HOME, sectionRootLanding} from '../navigation/sections';
    import {createCitiesQuery, resolveCity, selectCity, selectedCity} from '$lib/cityStore';

    let {children}: {children: Snippet} = $props();

    let citiesQuery = createCitiesQuery();

    $effect(() => {
        const cities = citiesQuery.data;
        if (!cities) return;
        const city = resolveCity(cities, page.params.cityId, $selectedCity);
        selectCity(city);
        const landing = city && sectionRootLanding(page.route.id, city.id);
        if (landing) goto(landing, {replaceState: true});
    });

    onMount(loadCurrentUser);

    async function loadCurrentUser() {
        try {
            const user = await apiFetch<CurrentUser>('/api/v1/users/me');
            currentUser.set(user);
            leaveIfForbidden(user);
        } catch {
            currentUser.set(null);
            goto('/');
        }
    }

    function leaveIfForbidden(user: CurrentUser) {
        if (!canAccess(page.route.id, user.roles)) {
            goto(DASHBOARD_HOME);
        }
    }
</script>

<Sidebar.Provider
        style="--sidebar-width: calc(var(--spacing) * 64); --header-height: calc(var(--spacing) * 12 + 1px);"
>
    <AppSidebar variant="sidebar"/>
    <Sidebar.Inset>
        <SiteHeader/>
        <div class="p-3 sm:p-4 lg:p-6 h-full min-w-0">
            {@render children()}
        </div>
    </Sidebar.Inset>
</Sidebar.Provider>
