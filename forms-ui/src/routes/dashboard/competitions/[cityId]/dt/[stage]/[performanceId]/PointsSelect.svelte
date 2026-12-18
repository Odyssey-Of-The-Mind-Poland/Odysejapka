<script lang="ts">
    import * as Select from "$lib/components/ui/select/index.js";

    interface Props {
        options: number[];
        value?: number | string | null;
        disabled?: boolean;
        /** Shown above the field below `lg`; from `lg` up `wideLabel` is shown instead. */
        label: string;
        /** Defaults to `label`. Judge columns pass "Punkty" here, as the header row names the judge. */
        wideLabel?: string;
        placeholder?: string;
    }

    let {options, value = $bindable(), disabled = false, label, wideLabel = label, placeholder = 'Wybierz'}: Props = $props();

    let stringValue = $derived(
        value !== null && value !== undefined ? String(value) : undefined
    );

    function handleValueChange(newValue: string | undefined) {
        value = newValue ? Number(newValue) : null;
    }
</script>

<div class="flex flex-col gap-1">
    <span class="text-[10px] text-muted-foreground leading-none">
        <span class="lg:hidden">{label}</span>
        <span class="hidden lg:inline">{wideLabel}</span>
    </span>
    <Select.Root
        type="single"
        value={stringValue}
        onValueChange={handleValueChange}
        disabled={disabled}
    >
        <!-- The trigger sets its height through `data-[size=default]:`, which
             outranks a plain `lg:h-8`, so the override needs the same selector. -->
        <Select.Trigger class="w-full text-sm tabular-nums lg:w-[5.5rem] lg:data-[size=default]:h-8" disabled={disabled}>
            <span class={stringValue === undefined ? 'text-muted-foreground' : ''}>{stringValue ?? placeholder}</span>
        </Select.Trigger>
        <Select.Content>
            <Select.Group>
                {#each options as option}
                    <Select.Item value={String(option)} label={String(option)}>
                        {option}
                    </Select.Item>
                {/each}
            </Select.Group>
        </Select.Content>
    </Select.Root>
</div>
