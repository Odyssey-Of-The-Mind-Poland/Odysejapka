<script lang="ts">
    import type { OvertimeData } from "./types";
    import { Input } from "$lib/components/ui/input";

    interface Props {
        value: OvertimeData | null | undefined;
        onValueChange: (data: OvertimeData) => void;
    }

    let { value, onValueChange }: Props = $props();

    let overtimeValue = $state(value?.value.toString() ?? '1');
    let overtimeSeconds = $state(value?.seconds.toString() ?? '2');

    $effect(() => {
        if (value) {
            overtimeValue = value.value.toString();
            overtimeSeconds = value.seconds.toString();
        }
    });

    function updateValue() {
        const numValue = parseFloat(overtimeValue) || 1;
        const numSeconds = parseFloat(overtimeSeconds) || 2;
        onValueChange({
            value: numValue,
            seconds: numSeconds
        });
    }
</script>

<span class="inline-flex flex-wrap items-center gap-2 leading-8 text-sm">
    <Input
        value={overtimeValue}
        onchange={(e) => {
            overtimeValue = e.currentTarget.value;
            updateValue();
        }}
        class="h-8 w-16 px-2 text-center"
        type="number"
        step="1"
        min="0"
        max="10"
    />

    <span>punktów za każde</span>

    <Input
        value={overtimeSeconds}
        onchange={(e) => {
            overtimeSeconds = e.currentTarget.value;
            updateValue();
        }}
        class="h-8 w-16 px-2 text-center"
        type="number"
        step="1"
        min="0"
        max="10"
    />

    <span>sekund</span>
</span>