<script lang="ts">
    import * as Dialog from '$lib/components/ui/dialog/index.js';
    import {Button} from '$lib/components/ui/button/index.js';
    import {Spinner} from '$lib/components/ui/spinner';
    import {Input} from '$lib/components/ui/input';
    import {createOdysejaQuery, createPutMutation} from "$lib/queries";
    import type {City, JudgeTeam} from "./types";
    import {toast} from "svelte-sonner";

    let {open = $bindable(), problem}: {
        open: boolean, problem: string
    } = $props();

    let cityQuery = createOdysejaQuery<City[]>({
        queryKey: ['city'],
        path: `/api/v1/city`,
        enabled: open
    });
    let judgeTeamQuery = $derived(createOdysejaQuery<JudgeTeam[]>({
        queryKey: ['judgeTeams', problem],
        path: `/api/v1/form/${problem}/judge-teams`,
    }));
    let cities = $derived(cityQuery.data ?? []);
    let judgeTeams = $state<JudgeTeam[]>([]);
    let originalJudgeTeams = $state<JudgeTeam[]>([]);
    let initialized = false;

    let isDirty = $derived(JSON.stringify(judgeTeams) !== JSON.stringify(originalJudgeTeams));

    $effect(() => {
        if (open) {
            cityQuery.refetch();
        }
    });

    $effect(() => {
        if (open && judgeTeamQuery.data && !initialized) {
            initialized = true;
            judgeTeams = JSON.parse(JSON.stringify(judgeTeamQuery.data));
            originalJudgeTeams = JSON.parse(JSON.stringify(judgeTeamQuery.data));
        }
    });

    function updateJudgeTeam(cityId: number, field: keyof JudgeTeam["judgeCount"], e: Event) {
        let team = judgeTeams.find(team => team.cityId === cityId);
        if (!team) {
            judgeTeams.push({problem: Number(problem), cityId, judgeCount: {dtA: 1, dtB: 1, style: 1}});
            team = judgeTeams[judgeTeams.length - 1];
        }
        team.judgeCount[field] = Number((e.target as HTMLInputElement).value);
    }

    let judgeTeamSaveMutation = $derived(createPutMutation<JudgeTeam[]>({
        path: `/api/v1/form/${problem}/judge-teams`,
        queryKey: ['judgeTeams', problem],
        onSuccess: data => {
            toast.success("Zespół sędziowski zapisany pomyślnie");
        }
    }))

    function saveJudgeTeams() {
        judgeTeamSaveMutation.mutate(judgeTeams);
        open = false;
        originalJudgeTeams = JSON.parse(JSON.stringify(judgeTeams));
    }

    function cancelChanges() {
        open = false;
        judgeTeams = JSON.parse(JSON.stringify(originalJudgeTeams));
    }

</script>

{#snippet countInput(city: City, field: keyof JudgeTeam["judgeCount"], label: string)}
    <Input
            type="number"
            min="0"
            inputmode="numeric"
            aria-label="{label} – {city.name}"
            class="mx-auto w-16 text-center tabular-nums"
            value={judgeTeams.find(team => team.cityId === city.id)?.judgeCount[field] ?? 1}
            oninput={(e) => updateJudgeTeam(city.id, field, e)}
    />
{/snippet}

<Dialog.Root open={open} onOpenChange={v => (open = v)}>
    <Dialog.Content class="sm:max-w-xl">
        <Dialog.Header>
            <Dialog.Title>Zespoły sędziowskie</Dialog.Title>
            <Dialog.Description>Liczba sędziów w każdym konkursie dla problemu {problem}.</Dialog.Description>
        </Dialog.Header>

        {#if cityQuery.isPending}
            <div class="flex justify-center py-8">
                <Spinner size="sm"/>
            </div>
        {:else if cityQuery.error}
            <p class="text-sm text-destructive">{String(cityQuery.error)}</p>
        {:else}
            <div class="overflow-x-auto rounded-lg border">
                <table class="w-full text-sm">
                    <thead class="bg-muted/50 text-xs text-muted-foreground">
                    <tr>
                        <th class="px-3 py-2 text-left font-medium">Konkurs</th>
                        <th class="px-2 py-2 font-medium">DT A</th>
                        <th class="px-2 py-2 font-medium">DT B</th>
                        <th class="px-2 py-2 font-medium">Styl</th>
                    </tr>
                    </thead>
                    <tbody class="divide-y">
                    {#each cities as city (city.id)}
                        <tr>
                            <td class="px-3 py-2">
                                <p class="font-medium">{city.name}</p>
                                <p class="text-xs text-muted-foreground">{city.level === "FINAL"
                                    ? "Finał Ogólnopolski"
                                    : "Finał Regionalny"
                                }</p>
                            </td>
                            <td class="px-2 py-2">{@render countInput(city, 'dtA', 'Sędziowie A')}</td>
                            <td class="px-2 py-2">{@render countInput(city, 'dtB', 'Sędziowie B')}</td>
                            <td class="px-2 py-2">{@render countInput(city, 'style', 'Sędziowie stylu')}</td>
                        </tr>
                    {/each}
                    </tbody>
                </table>
            </div>
        {/if}

        <Dialog.Footer>
            <Button onclick={cancelChanges} variant="outline">Anuluj</Button>
            <Button onclick={saveJudgeTeams} disabled={!isDirty}>Zapisz</Button>
        </Dialog.Footer>
    </Dialog.Content>
</Dialog.Root>
