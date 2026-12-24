<script lang="ts">
    import {Spinner} from "$lib/components/ui/spinner";
    import {Button} from "$lib/components/ui/button";
    import {Input} from "$lib/components/ui/input";
    import {Switch} from "$lib/components/ui/switch";
    import * as Select from "$lib/components/ui/select/index.js";
    import {createOdysejaQuery, createPutMutation} from "$lib/queries";
    import {createCitiesQuery} from "$lib/cityStore";
    import {toast} from "svelte-sonner";

    type JudgeCount = { dtA: number; dtB: number; style: number };
    type GroupId = { problem: number | null; age: number | null; league: string | null; stage: number | null };
    type CompetitorGroup = {
        id: number | null;
        cityId: number;
        groupId: GroupId;
        stage: number | null;
        judgeCount: JudgeCount;
    };

    const FIELDS: { key: keyof JudgeCount; label: string }[] = [
        {key: 'dtA', label: 'DT A'},
        {key: 'dtB', label: 'DT B'},
        {key: 'style', label: 'Styl'},
    ];

    const citiesQuery = createCitiesQuery();
    let cities = $derived(citiesQuery.data ?? []);
    let selectedCityId = $state<number | null>(null);
    let cityId = $derived(selectedCityId ?? cities[0]?.id ?? null);

    let groupsQuery = $derived(createOdysejaQuery<CompetitorGroup[]>({
        queryKey: ['competitorGroups', String(cityId)],
        path: `/api/v1/competitor-group/city/${cityId}`,
        enabled: cityId !== null,
    }));
    let groups = $derived(groupsQuery.data ?? []);

    // Unsaved changes, by group, and the stages whose switch the user flipped.
    let edits = $state<Record<string, JudgeCount>>({});
    let sameOverride = $state<Record<string, boolean>>({});

    const keyOf = (g: CompetitorGroup) => `${g.groupId.problem}-${g.groupId.age}-${g.groupId.league}`;
    const countOf = (g: CompetitorGroup): JudgeCount => edits[keyOf(g)] ?? g.judgeCount;
    const groupLabel = (g: CompetitorGroup) =>
        `Problem ${g.groupId.problem} · Grupa ${g.groupId.age}${g.groupId.league ? ` · Liga ${g.groupId.league}` : ''}`;

    type Stage = { stage: number | null; groups: CompetitorGroup[] };
    let stages = $derived.by(() => {
        const byStage = new Map<number | null, CompetitorGroup[]>();
        for (const g of groups) byStage.set(g.stage, [...(byStage.get(g.stage) ?? []), g]);
        return [...byStage.entries()].map(([stage, groups]): Stage => ({stage, groups}));
    });

    const stageKey = (s: Stage) => `${cityId}-${s.stage}`;
    const allEqual = (s: Stage) =>
        s.groups.every((g) => FIELDS.every(({key}) => countOf(g)[key] === countOf(s.groups[0])[key]));
    const isSame = (s: Stage) => sameOverride[stageKey(s)] ?? (s.groups.length > 1 && allEqual(s));

    function setGroup(g: CompetitorGroup, field: keyof JudgeCount, value: string) {
        edits[keyOf(g)] = {...countOf(g), [field]: Math.max(0, Math.floor(Number(value) || 0))};
    }

    function setStage(s: Stage, field: keyof JudgeCount, value: string) {
        s.groups.forEach((g) => setGroup(g, field, value));
    }

    function toggleSame(s: Stage, on: boolean) {
        sameOverride[stageKey(s)] = on;
        // The stage value starts from its first group.
        if (on) {
            const first = countOf(s.groups[0]);
            s.groups.forEach((g) => (edits[keyOf(g)] = {...first}));
        }
    }

    let isDirty = $derived(groups.some((g) => FIELDS.some(({key}) => countOf(g)[key] !== g.judgeCount[key])));

    let saveMutation = $derived(createPutMutation<unknown, { groups: { groupId: GroupId; judgeCount: JudgeCount }[] }>({
        path: `/api/v1/competitor-group/city/${cityId}/judge-counts`,
        queryKey: ['competitorGroups', String(cityId)],
        onSuccess: () => {
            edits = {};
            toast.success("Zespoły sędziowskie zapisane pomyślnie");
        },
    }));

    function save() {
        saveMutation.mutate({groups: groups.map((g) => ({groupId: g.groupId, judgeCount: countOf(g)}))});
    }

    function changeCity(value: string) {
        selectedCityId = Number(value);
        edits = {};
    }
</script>

{#snippet countInput(label: string, value: number, disabled: boolean, oninput: (e: Event) => void)}
    <Input
            type="number"
            min="0"
            inputmode="numeric"
            aria-label={label}
            class="w-16 text-center tabular-nums"
            {value}
            {disabled}
            {oninput}
    />
{/snippet}

<div class="flex flex-col gap-6">
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div class="flex flex-col gap-1">
            <h1 class="text-xl font-semibold tracking-tight sm:text-2xl">Zespoły sędziowskie</h1>
            <p class="text-sm text-muted-foreground">
                Liczba sędziów w każdej grupie konkurujących drużyn (miasto, problem, grupa wiekowa, liga).
            </p>
        </div>
        <div class="flex flex-col gap-2 sm:flex-row sm:items-center">
            <Select.Root type="single" value={cityId !== null ? String(cityId) : undefined} onValueChange={changeCity}>
                <Select.Trigger class="w-full sm:w-[220px]">
                    {cities.find((c) => c.id === cityId)?.name ?? 'Wybierz konkurs'}
                </Select.Trigger>
                <Select.Content>
                    {#each cities as city (city.id)}
                        <Select.Item value={String(city.id)}>{city.name}</Select.Item>
                    {/each}
                </Select.Content>
            </Select.Root>
            <Button onclick={save} disabled={!isDirty || saveMutation.isPending}>
                {saveMutation.isPending ? 'Zapisywanie...' : 'Zapisz'}
            </Button>
        </div>
    </div>

    {#if citiesQuery.isPending || (cityId !== null && groupsQuery.isPending)}
        <div class="flex justify-center py-8">
            <Spinner size="sm"/>
        </div>
    {:else if groupsQuery.error}
        <p class="text-sm text-destructive">{String(groupsQuery.error)}</p>
    {:else if stages.length === 0}
        <p class="text-sm text-muted-foreground">Ten konkurs nie ma jeszcze drużyn w harmonogramie.</p>
    {:else}
        {#each stages as s (s.stage)}
            {@const same = isSame(s)}
            <section class="overflow-hidden rounded-xl border bg-card shadow-sm">
                <header class="flex flex-col gap-3 border-b bg-muted/40 px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
                    <div class="flex items-center gap-3">
                        <h2 class="font-medium">{s.stage === null ? 'Bez sceny' : `Scena ${s.stage}`}</h2>
                        <label class="flex items-center gap-2 text-sm text-muted-foreground">
                            <Switch checked={same} onCheckedChange={(on) => toggleSame(s, on)}/>
                            Ta sama liczba sędziów na scenie
                        </label>
                    </div>
                    {#if same}
                        <div class="flex items-center gap-3">
                            {#each FIELDS as {key, label} (key)}
                                <div class="flex flex-col items-center gap-1 text-xs text-muted-foreground">
                                    {label}
                                    {@render countInput(`${label} – scena`, countOf(s.groups[0])[key], false, (e) => setStage(s, key, (e.target as HTMLInputElement).value))}
                                </div>
                            {/each}
                        </div>
                    {/if}
                </header>

                <table class="w-full text-sm">
                    {#if !same}
                        <thead class="text-xs text-muted-foreground">
                        <tr>
                            <th class="px-4 py-2 text-left font-medium">Grupa</th>
                            {#each FIELDS as {key, label} (key)}
                                <th class="px-2 py-2 font-medium">{label}</th>
                            {/each}
                        </tr>
                        </thead>
                    {/if}
                    <tbody class="divide-y">
                    {#each s.groups as g (keyOf(g))}
                        <tr class={same ? 'opacity-50' : ''}>
                            <td class="px-4 py-2">{groupLabel(g)}</td>
                            {#each FIELDS as {key, label} (key)}
                                <td class="px-2 py-2">
                                    <div class="flex justify-center">
                                        {@render countInput(`${label} – ${groupLabel(g)}`, countOf(g)[key], same, (e) => setGroup(g, key, (e.target as HTMLInputElement).value))}
                                    </div>
                                </td>
                            {/each}
                        </tr>
                    {/each}
                    </tbody>
                </table>
            </section>
        {/each}
    {/if}
</div>
