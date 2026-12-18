<script lang="ts">
    import type { OvertimeData } from "./types";
    import { Input } from "$lib/components/ui/input";
    import { declineWord } from "$lib/utils/polish-declension";

    interface Props {
        value: OvertimeData | null | undefined;
        onValueChange: (data: OvertimeData) => void;
    }

    let { value, onValueChange }: Props = $props();

    let overtimeValue = $state(value?.points.toString() ?? '1');
    let overtimeSeconds = $state(value?.seconds.toString() ?? '2');

    $effect(() => {
        if (value) {
            overtimeValue = value.points.toString();
            overtimeSeconds = value.seconds.toString();
        }
    });

    function updateValue() {
        const numValue = parseInt(overtimeValue) || 0;
        const numSeconds = parseInt(overtimeSeconds) || 1;
        onValueChange({
            points: numValue,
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

    <span>{declineWord("punkt", parseInt(overtimeValue))} za
        {declineWord("każda", parseInt(overtimeSeconds), "ACCUSATIVE")}
        {declineWord("napoczęta", parseInt(overtimeSeconds), "ACCUSATIVE")}
    </span>

    <Input
        value={overtimeSeconds}
        onchange={(e) => {
            overtimeSeconds = e.currentTarget.value;
            updateValue();
        }}
        class="h-8 w-16 px-2 text-center"
        type="number"
        step="1"
        min="1"
        max="10"
    />

    <span>{declineWord("sekunda", parseInt(overtimeSeconds), "ACCUSATIVE")}</span>
</span>