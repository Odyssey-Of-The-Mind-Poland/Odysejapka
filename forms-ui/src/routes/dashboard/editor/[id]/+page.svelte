<script lang="ts">
    import {Spinner} from "$lib/components/ui/spinner";
    import {page} from "$app/state";
    import {createOdysejaQuery, createPutMutation} from "$lib/queries";
    import {Button} from "$lib/components/ui/button";
    import {toast} from "svelte-sonner";
    import {defaultEntry, type FormEntryType, type FormData, type JudgeTeam, type PenaltyType} from "./types";
    import {recalculateSortIndexes} from "./sortIndexUtils";
    import ScoringCard from "./ScoringCard.svelte";
    import StyleCard from "./StyleCard.svelte";
    import PenaltyCard from "./PenaltyCard.svelte";
    import TranslationTab from "./TranslationTab.svelte";
    import JudgeTeamsDialog from "./JudgeTeamsDialog.svelte";
    import SaveIcon from "@lucide/svelte/icons/save";
    import UsersIcon from "@lucide/svelte/icons/users";

    let activeTab = $state<'editor' | 'translation'>('editor');
    let problem = $derived(String(page.params.id));
    let formQuery = $derived(createOdysejaQuery<FormData>({
        queryKey: ['problems'],
        path: `/api/v1/form/${problem}`,
    }));

    let form = $state<FormData>()

    $effect(() => {
        form = formQuery.data;
    })
    let openJudgeTeamsDialog = $state(false);

    function addEntry(category: 'dtEntries' | 'styleEntries' | 'penaltyEntries', type: 'SCORING' | 'SECTION' | 'SCORING_GROUP' | 'STYLE' | 'PENALTY', penaltyType?: PenaltyType) {
        const newEntry: FormEntryType = defaultEntry(type, penaltyType)
        form = {
            ...(form ?? {dtEntries: [], styleEntries: [], penaltyEntries: []}),
            [category]: recalculateSortIndexes([...(form?.[category] ?? []), newEntry]),
        } as FormData;
    }

    function removeEntry(category: 'dtEntries' | 'styleEntries' | 'penaltyEntries', index: number) {
        if (form) {
            form[category] = recalculateSortIndexes(form[category].filter((_, i) => i !== index));
        }
    }

    function judgeTeamsDialogHandler() {
        openJudgeTeamsDialog = true;
    }

    let formSaveMutation = $derived(createPutMutation<FormData>({
        path: `/api/v1/form/${problem}`,
        queryKey: ['problems'],
        onSuccess: data => {
            toast.success("Formularz zapisany pomyślnie");
        }
    }))

    function saveForm() {
        formSaveMutation.mutate(form)
    }

</script>

{#if formQuery.error}
    <div class="rounded-lg border border-destructive/30 bg-destructive/5 p-6 text-center">
        <p class="font-medium text-destructive">Błąd ładowania formularza</p>
        <p class="mt-1 text-sm text-muted-foreground">{String(formQuery.error)}</p>
    </div>
{:else if formQuery.isPending || !form}
    <div class="flex justify-center py-16">
        <Spinner size="sm"/>
    </div>
{:else}
    <div class="flex flex-col gap-6 p-0 sm:p-6">
        <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div class="flex flex-col gap-1">
                <span class="text-xs text-muted-foreground">Edytor formularza</span>
                <h1 class="text-xl font-semibold tracking-tight sm:text-2xl">Problem {problem}</h1>
            </div>
            <div class="flex flex-col gap-2 sm:flex-row">
                <Button variant="outline" onclick={judgeTeamsDialogHandler}>
                    <UsersIcon/>
                    Zespoły sędziowskie
                </Button>
                <Button onclick={saveForm} disabled={formSaveMutation.isPending}>
                    <SaveIcon/>
                    {formSaveMutation.isPending ? 'Zapisywanie...' : 'Zapisz'}
                </Button>
            </div>
        </div>

        <div class="flex gap-1 overflow-x-auto rounded-lg bg-muted p-1 w-full sm:w-fit [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
            <button
                class="flex-1 whitespace-nowrap rounded-md px-3 py-2 text-sm font-medium transition-colors no-underline cursor-pointer sm:flex-none sm:py-1.5
                    {activeTab === 'editor'
                        ? 'bg-background text-foreground shadow-sm'
                        : 'text-muted-foreground hover:text-foreground'}"
                onclick={() => activeTab = 'editor'}
            >
                Formularz
            </button>
            <button
                class="flex-1 whitespace-nowrap rounded-md px-3 py-2 text-sm font-medium transition-colors no-underline cursor-pointer sm:flex-none sm:py-1.5
                    {activeTab === 'translation'
                        ? 'bg-background text-foreground shadow-sm'
                        : 'text-muted-foreground hover:text-foreground'}"
                onclick={() => activeTab = 'translation'}
            >
                Tłumaczenie
            </button>
        </div>

        {#if activeTab === 'editor'}
            <div class="flex flex-col gap-6">
                <ScoringCard
                        title="Punktacja długoterminowa"
                        entries={form.dtEntries}
                        bind:form={form}
                        onAddEntry={addEntry}
                        onRemoveEntry={removeEntry}
                />

                <StyleCard
                        title="Styl"
                        entries={form.styleEntries}
                        bind:form={form}
                        onAddEntry={addEntry}
                        onRemoveEntry={removeEntry}
                />

                <PenaltyCard
                        title="Karne"
                        entries={form.penaltyEntries}
                        bind:form={form}
                        onAddEntry={addEntry}
                        onRemoveEntry={removeEntry}
                />
            </div>
        {:else}
            <TranslationTab bind:form={form} />
        {/if}
        <JudgeTeamsDialog bind:open={openJudgeTeamsDialog} problem={problem}/>
    </div>
{/if}