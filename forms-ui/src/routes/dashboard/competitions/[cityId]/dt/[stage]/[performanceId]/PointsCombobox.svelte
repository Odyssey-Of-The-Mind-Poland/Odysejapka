<script lang="ts">
    import * as Input from "$lib/components/ui/input/index.js";
    import {enterToNext} from "$lib/utils/enter-nav";
    import {cn} from "$lib/utils.js";

    interface Props {
        options: number[];
        value?: number | string | null;
        disabled?: boolean;
        /** Shown above the field below `lg`; from `lg` up `wideLabel` is shown instead. */
        label: string;
        /** Defaults to `label`. Judge columns pass "Punkty" here, as the header row names the judge. */
        wideLabel?: string;
        placeholder?: string;
        /** Enter moves down this column (one judge), then to the top of the next one. */
        navColumn?: string;
    }

    let {options, value = $bindable(), disabled = false, label, wideLabel = label, placeholder = 'Punkty', navColumn = 'value'}: Props = $props();

    const fromValue = (v: number | string | null | undefined) => v !== null && v !== undefined ? String(v) : '';

    let text = $state(fromValue(value));
    let focused = $state(false);
    let open = $state(false);
    // The list is filtered only by what the user typed, not by the stored value.
    let typed = $state(false);
    let active = $state(0);
    let input: HTMLInputElement | null = $state(null);
    let pos = $state({left: 0, top: 0, width: 0, up: false});

    // Follow outside changes (loading a saved form), but never rewrite what is being typed.
    $effect(() => {
        const external = fromValue(value);
        if (!focused && external !== text) text = external;
    });

    let filtered = $derived(typed && text !== '' ? options.filter(o => String(o).startsWith(text)) : options);

    function place() {
        if (!input) return;
        const r = input.getBoundingClientRect();
        const up = window.innerHeight - r.bottom < 220 && r.top > 220;
        pos = {left: r.left, top: up ? r.top : r.bottom, width: Math.max(r.width, 88), up};
    }

    function show() {
        if (disabled) return;
        open = true;
        place();
        const i = filtered.findIndex(o => String(o) === text);
        active = i >= 0 ? i : 0;
    }

    $effect(() => {
        if (!open) return;
        const reposition = () => place();
        window.addEventListener('scroll', reposition, true);
        window.addEventListener('resize', reposition);
        return () => {
            window.removeEventListener('scroll', reposition, true);
            window.removeEventListener('resize', reposition);
        };
    });

    // A key that would make the text match no option never reaches the input.
    function handleBeforeInput(e: InputEvent) {
        if (!e.data || !e.inputType.startsWith('insert')) return;
        const el = e.currentTarget as HTMLInputElement;
        const next = el.value.slice(0, el.selectionStart ?? 0) + e.data + el.value.slice(el.selectionEnd ?? 0);
        if (!options.some(o => String(o).startsWith(next))) e.preventDefault();
    }

    function handleInput() {
        typed = true;
        if (text === '') {
            value = null;
        } else {
            const exact = options.find(o => String(o) === text);
            if (exact !== undefined) value = exact;
        }
        open = true;
        place();
        const i = filtered.findIndex(o => String(o) === text);
        active = i >= 0 ? i : 0;
    }

    function choose(option: number) {
        value = option;
        text = String(option);
        typed = false;
        open = false;
    }

    function handleKeydown(e: KeyboardEvent) {
        if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            e.preventDefault();
            if (!open) return show();
            const n = filtered.length;
            if (n > 0) active = (active + (e.key === 'ArrowDown' ? 1 : n - 1)) % n;
        } else if (e.key === 'Escape' && open) {
            e.preventDefault();
            e.stopPropagation();
            open = false;
            text = fromValue(value);
            typed = false;
        } else if (e.key === 'Enter') {
            // Enter always commits the highlighted option (the first one by default).
            if (open && filtered.length > 0) choose(filtered[Math.min(active, filtered.length - 1)]);
            open = false;
            enterToNext(e);
        }
    }
</script>

<div class="flex flex-col gap-1">
    <span class="text-[10px] text-muted-foreground leading-none">
        <span class="lg:hidden">{label}</span>
        <span class="hidden lg:inline">{wideLabel}</span>
    </span>
    <Input.Input
        bind:ref={input}
        type="text"
        inputmode="numeric"
        autocomplete="off"
        role="combobox"
        aria-expanded={open}
        aria-autocomplete="list"
        data-nav="column"
        data-nav-col={navColumn}
        class="w-full text-sm tabular-nums text-center lg:w-[5.5rem] lg:h-8"
        {disabled}
        {placeholder}
        bind:value={text}
        onbeforeinput={handleBeforeInput}
        oninput={handleInput}
        onkeydown={handleKeydown}
        onclick={show}
        onfocus={(e) => {
            focused = true;
            typed = false;
                e.currentTarget.select();
            show();
        }}
        onblur={() => {
            focused = false;
            open = false;
            typed = false;
            text = fromValue(value);
        }}
    />
</div>

{#if open && filtered.length > 0}
    <!-- Fixed, because the form cards clip overflow. mousedown must not take focus from the input. -->
    <ul
        role="listbox"
        class="bg-popover text-popover-foreground fixed z-50 max-h-52 overflow-auto rounded-md border p-1 shadow-md"
        style="left:{pos.left}px; width:{pos.width}px; {pos.up ? `bottom:${window.innerHeight - pos.top + 4}px` : `top:${pos.top + 4}px`}"
    >
        {#each filtered as option, i (option)}
            <li
                role="option"
                aria-selected={i === active}
                class={cn(
                    "cursor-pointer rounded-sm px-2 py-1.5 text-center text-sm tabular-nums",
                    i === active && "bg-accent text-accent-foreground",
                    String(option) === fromValue(value) && "font-semibold"
                )}
                onmousedown={(e) => {
                    e.preventDefault();
                    choose(option);
                }}
                onmouseenter={() => (active = i)}
            >
                {option}
            </li>
        {/each}
    </ul>
{/if}
