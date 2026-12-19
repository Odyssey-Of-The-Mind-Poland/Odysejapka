import type {Role} from "$lib/userStore";
import {DASHBOARD_ROOT, nav, withoutRouteGroups, type LabelContext, type NavNode} from "./tree";

type TrailStep = { node: NavNode; segments: string[] };

export type Crumb = { name: string; href: string; current: boolean };

// Nodes matched by a SvelteKit route id such as
// `/dashboard/competitions/[cityId]/dt/[stage]`, outermost first.
export function trail(rawRouteId: string | null): TrailStep[] {
    const routeId = withoutRouteGroups(rawRouteId);
    if (!routeId?.startsWith(`${DASHBOARD_ROOT}/`)) return [];
    const segments = routeId.slice(DASHBOARD_ROOT.length + 1).split('/');
    const steps: TrailStep[] = [];
    let level: Record<string, NavNode> | undefined = nav;
    for (const [depth, segment] of segments.entries()) {
        const node: NavNode | undefined = level?.[segment];
        if (!node) break;
        steps.push({node, segments: segments.slice(0, depth + 1)});
        level = node.children;
    }
    return steps;
}

export function hasAnyRole(required: Role[] | undefined, roles: Role[] = []): boolean {
    return !required || required.some((role) => roles.includes(role));
}

export function canAccess(routeId: string | null, roles: Role[]): boolean {
    return trail(routeId).every(({node}) => hasAnyRole(node.requiredRoles, roles));
}

export function breadcrumbs(routeId: string | null, ctx: LabelContext): Crumb[] {
    const crumbs = trail(routeId).flatMap((step) => {
        const name = labelOf(step.node, ctx);
        return name ? [{name, href: hrefOf(step, ctx.params), current: false}] : [];
    });
    const last = crumbs.at(-1);
    if (last) last.current = true;
    return crumbs;
}

function labelOf(node: NavNode, ctx: LabelContext): string | undefined {
    return typeof node.label === 'function' ? node.label(ctx) : node.label;
}

function hrefOf({node, segments}: TrailStep, params: LabelContext['params']): string {
    const path = segments.map((segment) => isParam(segment) ? params[segment.slice(1, -1)] : segment);
    const landing = node.noPage && node.children ? [Object.keys(node.children)[0]] : [];
    return [DASHBOARD_ROOT, ...path, ...landing].join('/');
}

function isParam(segment: string): boolean {
    return segment.startsWith('[');
}
