import IconUserCog from "@tabler/icons-svelte/icons/user-cog";
import IconTrophy from "@tabler/icons-svelte/icons/trophy";
import IconPaw from "@tabler/icons-svelte/icons/paw";
import IconTrees from "@tabler/icons-svelte/icons/trees";
import IconBuilding from "@tabler/icons-svelte/icons/building";
import IconListNumbers from "@tabler/icons-svelte/icons/list-numbers";
import IconFriends from "@tabler/icons-svelte/icons/friends";
import IconForms from "@tabler/icons-svelte/icons/forms";
import IconBulb from "@tabler/icons-svelte/icons/bulb";
import IconInfoCircle from "@tabler/icons-svelte/icons/info-circle";
import IconBuildingArch from "@tabler/icons-svelte/icons/building-arch";
import IconHeart from "@tabler/icons-svelte/icons/heart";
import IconAlertTriangle from "@tabler/icons-svelte/icons/alert-triangle";
import IconFileText from "@tabler/icons-svelte/icons/file-text";
import IconLayoutList from "@tabler/icons-svelte/icons/layout-list";
import IconFileSpreadsheet from "@tabler/icons-svelte/icons/file-spreadsheet";
import IconTool from "@tabler/icons-svelte/icons/tool";
import type {Role} from "$lib/userStore";
import type {City} from "$lib/cityStore";

// The single definition of dashboard navigation. The tree mirrors the folders
// under `src/routes/dashboard`: every key is a route segment, `[param]` included.
// The sidebar, breadcrumbs, section tabs and role checks are all derived from it,
// so pages never name themselves.

export const DASHBOARD_ROOT = '/dashboard';
export const CITY_SEGMENT = '[cityId]';

export type Icon = typeof IconUserCog;

export type LabelContext = {
    params: Partial<Record<string, string>>;
    // City named by the `cityId` param, once the cities list has loaded.
    city?: City;
    // `page.data`, for labels that need something a load function fetched.
    data: Record<string, any>;
};

export type NavNode = {
    // Crumb text. Nodes without a label add no crumb, which suits segments
    // that only make sense together with their children.
    label?: string | ((ctx: LabelContext) => string);
    icon?: Icon;
    // Any one of these roles is enough; checked on this node and all below it.
    requiredRoles?: Role[];
    // The route has no `+page` of its own, so links to it land on its first child.
    noPage?: boolean;
    children?: Record<string, NavNode>;
};

export type SectionNode = NavNode & { label: string; icon: Icon };

const cityLabel = ({city}: LabelContext) => city?.name ?? '...';

export const nav: Record<string, SectionNode> = {
    competitions: {
        label: "Formularze",
        icon: IconTrophy,
        children: {
            [CITY_SEGMENT]: {
                label: cityLabel,
                children: {
                    dt: {
                        label: "Problemy DT",
                        children: {
                            '[stage]': {
                                label: ({params}) => `Scena ${params.stage}`,
                                children: {
                                    '[performanceId]': {
                                        label: ({params}) => `Drużyna ${params.performanceId}`,
                                        children: {
                                            preview: {label: "Podgląd"},
                                        },
                                    },
                                },
                            },
                        },
                    },
                    spontany: {
                        label: "Spontany",
                        children: {
                            '[problem]': {
                                children: {
                                    '[age]': {
                                        children: {
                                            '[league]': {
                                                label: ({params}) => {
                                                    const league = params.league === '_' ? '' : params.league;
                                                    return `P${params.problem} G${params.age}${league ? ` ${league}` : ''}`;
                                                },
                                            },
                                        },
                                    },
                                },
                            },
                        },
                    },
                },
            },
        },
    },
    lappka: {
        label: "Łappka Omera",
        icon: IconPaw,
        requiredRoles: ['ADMINISTRATOR', 'LAPPKA'],
        children: {
            [CITY_SEGMENT]: {
                label: cityLabel,
                noPage: true,
                children: {
                    info: {label: "Informacje", icon: IconInfoCircle},
                    stages: {label: "Sceny", icon: IconBuildingArch},
                    sponsors: {label: "Sponsorzy", icon: IconHeart},
                    'breaking-change': {label: "Breaking Change", icon: IconAlertTriangle},
                },
            },
        },
    },
    zwierzyniec: {
        label: "Zwierzyniec",
        icon: IconTrees,
        requiredRoles: ['ADMINISTRATOR'],
        children: {
            [CITY_SEGMENT]: {
                label: cityLabel,
                noPage: true,
                children: {
                    rak: {label: "RAK", icon: IconFileText},
                    gad: {label: "GAD", icon: IconLayoutList},
                    sak: {label: "SAK", icon: IconFileSpreadsheet},
                    fixer: {label: "Fixer", icon: IconTool},
                },
            },
        },
    },
    users: {
        label: "Użytkownicy",
        icon: IconUserCog,
        requiredRoles: ['ADMINISTRATOR'],
        children: {
            '[id]': {label: ({data}) => data.user?.username ?? '...'},
        },
    },
    cities: {
        label: "Miasta",
        icon: IconBuilding,
        requiredRoles: ['ADMINISTRATOR'],
    },
    problems: {
        label: "Problemy",
        icon: IconListNumbers,
        requiredRoles: ['ADMINISTRATOR'],
    },
    ages: {
        label: "Grupy wiekowe",
        icon: IconFriends,
        requiredRoles: ['ADMINISTRATOR'],
    },
    editor: {
        label: "Edytor formularzy",
        icon: IconForms,
        requiredRoles: ['ADMINISTRATOR'],
        children: {
            'judge-teams': {label: "Zespoły sędziowskie"},
            '[id]': {label: ({params}) => `Problem ${params.id}`},
        },
    },
    'spontan-editor': {
        label: "Edytor spontanów",
        icon: IconBulb,
        requiredRoles: ['ADMINISTRATOR'],
    },
};

// SvelteKit route groups such as `(tabs)` only shape layouts; they are not URL segments.
export function withoutRouteGroups(routeId: string | null): string | null {
    return routeId?.replace(/\/\([^/]+\)(?=\/|$)/g, '') ?? null;
}
