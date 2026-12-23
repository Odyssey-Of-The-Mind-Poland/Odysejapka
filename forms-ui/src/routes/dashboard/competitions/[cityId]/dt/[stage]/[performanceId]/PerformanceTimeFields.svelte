<script lang="ts">
    import type {PerformanceTime} from "$lib/utils/form-results";
    import TimeDigitInput from "./TimeDigitInput.svelte";
    import ClockIcon from "@lucide/svelte/icons/clock";
    import TimerIcon from "@lucide/svelte/icons/timer";

    let {performanceAt = $bindable(), time = $bindable(), atError, timeError, atMissing = false, timeMissing = false}: {
        performanceAt: string;
        time: PerformanceTime;
        atError?: string;
        timeError?: string;
        atMissing?: boolean;
        timeMissing?: boolean;
    } = $props();

    const pad = (n: number | string) => String(n).padStart(2, '0');

    function parseAt(v: string) {
        const [h = '', m = ''] = (v ?? '').split(':');
        return {h: h ? pad(Number(h)) : '', m: m ? pad(Number(m)) : ''};
    }

    let hh = $state(parseAt(performanceAt).h);
    let mm = $state(parseAt(performanceAt).m);
    let min = $state(String(Number(time.minutes ?? 0)));
    let sec = $state(pad(Number(time.seconds ?? 0)));

    // Follow outside changes (a form loaded after the page), never rewrite what is being typed.
    $effect(() => {
        const at = parseAt(performanceAt);
        if (document.activeElement?.closest('[data-time-fields]')) return;
        hh = at.h;
        mm = at.m;
        min = String(Number(time.minutes ?? 0));
        sec = pad(Number(time.seconds ?? 0));
    });

    $effect(() => {
        performanceAt = hh === '' && mm === '' ? '' : `${pad(hh || 0)}:${pad(mm || 0)}`;
    });
    $effect(() => {
        time = {minutes: Number(min || 0), seconds: Number(sec || 0)};
    });
</script>

<div data-time-fields class="bg-card grid grid-cols-1 gap-4 rounded-xl border p-4 shadow-sm sm:grid-cols-2 sm:gap-6 sm:p-6">
    <div id="field-performance-at" data-missing={atMissing ? 'all' : undefined} class="flex items-center gap-4">
        <div class="bg-primary/10 flex size-10 shrink-0 items-center justify-center rounded-lg">
            <ClockIcon class="text-primary size-5" />
        </div>
        <div class="flex flex-col gap-1.5">
            <span class="text-muted-foreground text-xs font-medium">Godzina występu</span>
            <div class="flex items-center gap-1.5">
                <TimeDigitInput bind:text={hh} max={23} label="Godzina" placeholder="00" invalid={!!atError} id="performanceAt" />
                <span class="text-muted-foreground text-xl font-semibold">:</span>
                <TimeDigitInput bind:text={mm} max={59} label="Minuta" placeholder="00" invalid={!!atError} />
            </div>
            {#if atMissing}<p class="text-sm text-blue-600 dark:text-blue-400">do uzupełnienia</p>{/if}
            {#if atError}<p class="text-destructive text-sm">{atError}</p>{/if}
        </div>
    </div>

    <div id="field-performance-time" data-missing={timeMissing ? 'all' : undefined} class="flex items-center gap-4">
        <div class="bg-primary/10 flex size-10 shrink-0 items-center justify-center rounded-lg">
            <TimerIcon class="text-primary size-5" />
        </div>
        <div class="flex flex-col gap-1.5">
            <span class="text-muted-foreground text-xs font-medium">Czas trwania</span>
            <div class="flex items-center gap-1.5">
                <TimeDigitInput bind:text={min} max={99} label="Minuty" placeholder="8" invalid={!!timeError} id="performanceTimeMinutes" />
                <span class="text-muted-foreground text-sm">min</span>
                <TimeDigitInput bind:text={sec} max={59} label="Sekundy" placeholder="00" invalid={!!timeError} id="performanceTimeSeconds" />
                <span class="text-muted-foreground text-sm">s</span>
            </div>
            {#if timeMissing}<p class="text-sm text-blue-600 dark:text-blue-400">do uzupełnienia</p>{/if}
            {#if timeError}<p class="text-destructive text-sm">{timeError}</p>{/if}
        </div>
    </div>
</div>
