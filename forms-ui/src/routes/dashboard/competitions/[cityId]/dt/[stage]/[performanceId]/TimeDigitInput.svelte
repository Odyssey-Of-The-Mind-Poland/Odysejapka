<script lang="ts">
    import {enterToNext} from "$lib/utils/enter-nav";

    let {text = $bindable(), max, label, placeholder, invalid = false, id}: {
        /** Digits as typed; the parent turns them into the stored value. */
        text: string;
        max: number;
        label: string;
        placeholder: string;
        invalid?: boolean;
        id?: string;
    } = $props();

    const maxLength = String(max).length;

    // Only digits, and only as far as the field's maximum allows.
    function handleBeforeInput(e: InputEvent) {
        if (!e.data || !e.inputType.startsWith('insert')) return;
        const el = e.currentTarget as HTMLInputElement;
        const next = el.value.slice(0, el.selectionStart ?? 0) + e.data + el.value.slice(el.selectionEnd ?? 0);
        if (!/^\d+$/.test(next) || next.length > maxLength || Number(next) > max) e.preventDefault();
    }
</script>

<input
    {id}
    type="text"
    inputmode="numeric"
    autocomplete="off"
    maxlength={maxLength}
    {placeholder}
    aria-label={label}
    aria-invalid={invalid}
    data-nav="column"
    data-nav-col="time"
    bind:value={text}
    onbeforeinput={handleBeforeInput}
    onkeydown={enterToNext}
    onfocus={(e) => e.currentTarget.select()}
    class="border-input bg-background placeholder:text-muted-foreground/50 focus-visible:border-ring focus-visible:ring-ring/50 aria-invalid:border-destructive aria-invalid:ring-destructive/20 h-12 w-16 rounded-lg border text-center text-xl font-semibold tabular-nums shadow-xs transition-[color,box-shadow] outline-none focus-visible:ring-[3px]"
/>
