<script lang="ts">
	import { Input } from '$lib/components/ui/input/index.js';
	import { enterToNext } from '$lib/utils/enter-nav';
	import { cn } from '$lib/utils.js';

	type Choice = { value: string; label: string };

	let {
		options,
		value,
		onchange
	}: {
		options: Choice[];
		value: string;
		onchange: (value: string) => void;
	} = $props();

	const labelOf = (v: string) => options.find((o) => o.value === v)?.label ?? '';
	const starts = (o: Choice, t: string) => o.label.toLowerCase().startsWith(t.toLowerCase());

	let text = $state(labelOf(value));
	let focused = $state(false);
	let open = $state(false);
	let typed = $state(false);
	let active = $state(0);
	let input: HTMLInputElement | null = $state(null);
	let pos = $state({ left: 0, top: 0, width: 0, up: false });

	$effect(() => {
		const external = labelOf(value);
		if (!focused && external !== text) text = external;
	});

	let filtered = $derived(typed && text !== '' ? options.filter((o) => starts(o, text)) : options);

	function place() {
		if (!input) return;
		const r = input.getBoundingClientRect();
		const up = window.innerHeight - r.bottom < 160 && r.top > 160;
		pos = { left: r.left, top: up ? r.top : r.bottom, width: Math.max(r.width, 80), up };
	}

	function show() {
		open = true;
		place();
		const i = filtered.findIndex((o) => o.value === value);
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
		const next =
			el.value.slice(0, el.selectionStart ?? 0) + e.data + el.value.slice(el.selectionEnd ?? 0);
		if (!options.some((o) => starts(o, next))) e.preventDefault();
	}

	function handleInput() {
		typed = true;
		const exact = options.filter((o) => o.label.toLowerCase() === text.toLowerCase());
		if (exact.length === 1) onchange(exact[0].value);
		open = true;
		place();
		active = 0;
	}

	function choose(option: Choice) {
		onchange(option.value);
		text = option.label;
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
			text = labelOf(value);
			typed = false;
		} else if (e.key === 'Enter') {
			// Enter always commits the highlighted option (the first one by default).
			if (open && filtered.length > 0) choose(filtered[Math.min(active, filtered.length - 1)]);
			open = false;
			enterToNext(e);
		}
	}
</script>

<Input
	bind:ref={input}
	type="text"
	autocomplete="off"
	role="combobox"
	aria-expanded={open}
	aria-autocomplete="list"
	data-nav="row"
	class="mx-auto h-8 w-24 text-center text-sm"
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
		text = labelOf(value);
	}}
/>

{#if open && filtered.length > 0}
	<!-- Fixed, because the table scrolls. mousedown must not take focus from the input. -->
	<ul
		role="listbox"
		class="bg-popover text-popover-foreground fixed z-50 max-h-52 overflow-auto rounded-md border p-1 shadow-md"
		style="left:{pos.left}px; width:{pos.width}px; {pos.up
			? `bottom:${window.innerHeight - pos.top + 4}px`
			: `top:${pos.top + 4}px`}"
	>
		{#each filtered as option, i (option.value)}
			<li
				role="option"
				aria-selected={i === active}
				class={cn(
					'cursor-pointer rounded-sm px-2 py-1.5 text-center text-sm',
					i === active && 'bg-accent text-accent-foreground',
					option.value === value && 'font-semibold'
				)}
				onmousedown={(e) => {
					e.preventDefault();
					choose(option);
				}}
				onmouseenter={() => (active = i)}
			>
				{option.label}
			</li>
		{/each}
	</ul>
{/if}
