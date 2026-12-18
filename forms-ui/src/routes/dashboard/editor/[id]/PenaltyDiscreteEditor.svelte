<script lang="ts">
    import {CheckIcon, ChevronsUpDownIcon, XIcon} from '@lucide/svelte';
    import {Button} from "$lib/components/ui/button";
    import * as Command from '$lib/components/ui/command/index.js';
    import * as Popover from '$lib/components/ui/popover/index.js';
    import type {DiscreteData} from "./types";

    interface Props {
        value: DiscreteData | null | undefined;
        onValueChange: (data: DiscreteData) => void;
    }

    let {value, onValueChange}: Props = $props();

    const availableNumbers = Array.from({length: 101}, (_, i) => i);
    const id = $props.id();
    let open = $state(false);
    let selected = $derived(value?.values ?? []);

    function emit(values: number[]) {
        const normalized = [...new Set(values)]
            .filter((v) => Number.isFinite(v))
            .sort((a, b) => a - b);

        onValueChange({ values: normalized.length ? normalized : [1] });
    }

    function toggleSelection(n: number) {
        emit(selected.includes(n) ? selected.filter((x) => x !== n) : [...selected, n]);
    }

    function removeSelection(n: number) {
        emit(selected.filter((x) => x !== n));
    }
</script>

<div class="group flex min-w-0 flex-1 flex-col gap-1.5 sm:min-w-56">
    <label for={id} class="text-xs font-medium text-muted-foreground transition-colors group-focus-within:text-foreground">
        Wartości
    </label>
    <Popover.Root bind:open>
        <Popover.Trigger>
            {#snippet child({props})}
                <Button
                    {...props}
                    {id}
                    variant="outline"
                    role="combobox"
                    aria-expanded={open}
                    class="h-auto min-h-10 w-full justify-between px-2 py-1 font-normal hover:bg-transparent md:min-h-9"
                >
                    <span class="flex flex-wrap items-center gap-1">
                        {#each selected as n (n)}
                            <span class="inline-flex h-6 items-center gap-0.5 rounded-md border bg-muted pl-2 pr-0.5 text-xs font-medium tabular-nums">
                                {n}
                                <!-- Not a <button>: it lives inside the trigger button. -->
                                <span
                                    role="button"
                                    tabindex="-1"
                                    class="inline-flex size-5 items-center justify-center rounded-sm text-muted-foreground hover:bg-background hover:text-foreground"
                                    onclick={(e) => {
                                        e.stopPropagation();
                                        removeSelection(n);
                                    }}
                                    onkeydown={() => {}}
                                    title="Usuń wartość"
                                    aria-label="Usuń wartość {n}"
                                >
                                    <XIcon class="size-3"/>
                                </span>
                            </span>
                        {:else}
                            <span class="px-1 text-muted-foreground">Wybierz wartości</span>
                        {/each}
                    </span>
                    <ChevronsUpDownIcon class="size-4 shrink-0 text-muted-foreground" aria-hidden="true"/>
                </Button>
            {/snippet}
        </Popover.Trigger>
        <Popover.Content class="w-(--bits-popover-anchor-width) min-w-48 p-0" align="start">
            <Command.Root>
                <Command.Input placeholder="Szukaj..."/>
                <Command.List>
                    <Command.Empty>Brak wyników.</Command.Empty>
                    <Command.Group>
                        {#each availableNumbers as n (n)}
                            <Command.Item
                                value={n.toString()}
                                onSelect={() => toggleSelection(n)}
                            >
                                <span class="tabular-nums">{n}</span>
                                {#if selected.includes(n)}
                                    <CheckIcon class="ml-auto size-4"/>
                                {/if}
                            </Command.Item>
                        {/each}
                    </Command.Group>
                </Command.List>
            </Command.Root>
        </Popover.Content>
    </Popover.Root>
</div>
