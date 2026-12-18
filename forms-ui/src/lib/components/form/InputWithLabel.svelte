<script lang="ts">
    import {Input} from '$lib/components/ui/input';
    import type {HTMLInputAttributes} from 'svelte/elements';

    interface Props extends Omit<HTMLInputAttributes, 'id' | 'value'> {
        label: string;
        value: string;
        id?: string | number | null;
        class?: string;
        flexClass?: string;
        onInput?: (e: Event & { currentTarget: HTMLInputElement }) => void;
    }

    let {label, value = $bindable(), id, class: className = '', flexClass = 'flex-1', onInput, type, ...inputProps}: Props = $props();

    const fallbackId = $props.id();
    let inputId = $derived(id != null ? `input-${id}` : fallbackId);
</script>

<div class="group flex min-w-0 flex-col gap-1.5 {flexClass}">
    <label
            class="text-xs font-medium text-muted-foreground transition-colors group-focus-within:text-foreground"
            for={inputId}
    >
        {label}
    </label>
    <Input
        bind:value={value}
        class="w-full {className}"
        type={type ?? 'text'}
        id={inputId}
        oninput={onInput}
        {...(inputProps as any)}
    />
</div>
