import type {Role} from "$lib/userStore";
import {CITY_SEGMENT, DASHBOARD_ROOT, nav, withoutRouteGroups, type Icon} from "./tree";

// Top-level sections as the sidebar and tab bars see them.

export type NavTab = {
    id: string;
    label: string;
    icon?: Icon;
};

export type NavItem = {
    title: string;
    url: string;
    icon: Icon;
    requiredRoles?: Role[];
    // City-scoped sections live under `${url}/${cityId}/${tab.id}`.
    needsCity: boolean;
    tabs: NavTab[];
};

export const navItems: NavItem[] = Object.entries(nav).map(([segment, node]) => {
    const tabs = cityTabs(segment);
    return {
        title: node.label,
        url: sectionUrl(segment),
        icon: node.icon,
        requiredRoles: node.requiredRoles,
        needsCity: tabs.length > 0,
        tabs,
    };
});

export const DASHBOARD_HOME = sectionUrl('competitions');

export function sectionItem(segment: string): NavItem {
    return navItems.find((item) => item.url === sectionUrl(segment))!;
}

function cityTabs(segment: string): NavTab[] {
    const tabs = nav[segment]?.children?.[CITY_SEGMENT]?.children ?? {};
    return Object.entries(tabs).map(([id, node]) => ({id, label: node.label as string, icon: node.icon}));
}

// Without a tab, a section lands on its first one.
export function cityTabUrl(section: NavItem, cityId: number, tabId = section.tabs[0].id): string {
    return `${section.url}/${cityId}/${tabId}`;
}

// Tab segment of a route like `/dashboard/lappka/[cityId]/info`.
export function activeTabId(routeId: string | null): string | undefined {
    const [, , , citySegment, tab] = withoutRouteGroups(routeId)?.split('/') ?? [];
    return citySegment === CITY_SEGMENT ? tab : undefined;
}

export function citySectionOf(routeId: string | null): NavItem | undefined {
    const section = navItems.find((item) => routeId === item.url || routeId?.startsWith(`${item.url}/`));
    return section?.needsCity ? section : undefined;
}

// After switching city, stay on the same tab when the page is city-scoped.
export function sameTabInCity(routeId: string | null, cityId: number): string | undefined {
    const section = citySectionOf(routeId);
    return section && cityTabUrl(section, cityId, activeTabId(routeId));
}

// Section roots only ask to pick a city, so once one is known they forward to it.
export function sectionRootLanding(routeId: string | null, cityId: number): string | undefined {
    const section = citySectionOf(routeId);
    return section && routeId === section.url ? cityTabUrl(section, cityId) : undefined;
}

function sectionUrl(segment: string): string {
    return `${DASHBOARD_ROOT}/${segment}`;
}
