<script lang="ts">
    import * as Select from '$lib/components/ui/select/index.js';

    interface Props {
        label: string;
        value?: string | null;
        id?: string | number | null;
        flexClass?: string;
        disabled?: boolean;
        class?: string;
        onValueChange?: (value: string | undefined) => void;
        triggerContent: import('svelte').Snippet | (() => string);
        children: import('svelte').Snippet;
    }

    let {
        label,
        value = $bindable(),
        id,
        flexClass = 'flex-1',
        disabled = false,
        class: className = '',
        onValueChange,
        triggerContent,
        children
    }: Props = $props();

    let isFunction = typeof triggerContent === 'function';
    let triggerText = $derived(isFunction ? (triggerContent as () => string)() : '');
    let triggerSnippet = $derived(!isFunction ? (triggerContent as import('svelte').Snippet) : undefined);

    const fallbackId = $props.id();
    let selectId = $derived(id != null ? `select-${id}` : fallbackId);
    let selectValue = $state(value ?? undefined);

    $effect(() => {
        selectValue = value ?? undefined;
    });

    $effect(() => {
        value = selectValue ?? null;
    });
</script>

<div class="group flex min-w-0 flex-col gap-1.5 {flexClass}">
    <label
            class="text-xs font-medium text-muted-foreground transition-colors group-focus-within:text-foreground"
            for={selectId}
    >
        {label}
    </label>
    <Select.Root
        type="single"
        bind:value={selectValue}
        disabled={disabled}
        onValueChange={onValueChange}
    >
        <Select.Trigger class="w-full {className}" id={selectId} disabled={disabled}>
            <span class="truncate">
                {#if isFunction}
                    {triggerText}
                {:else if triggerSnippet}
                    {@render triggerSnippet()}
                {/if}
            </span>
        </Select.Trigger>
        <Select.Content>
            {@render children()}
        </Select.Content>
    </Select.Root>
</div>
