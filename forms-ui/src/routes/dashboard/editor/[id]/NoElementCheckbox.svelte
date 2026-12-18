<script lang="ts">
    import { Checkbox } from "$lib/components/ui/checkbox/index.js";
    import { Label } from "$lib/components/ui/label/index.js";

    interface Props {
        value: boolean;
    }

    let {value = $bindable()}: Props = $props();

    const checkboxId = $props.id();
</script>

<!-- h-9 matches the controls it sits next to, so it lines up with them. -->
<div class="flex h-9 shrink-0 items-center gap-2">
    <Checkbox id={checkboxId} bind:checked={value} />
    <Label for={checkboxId} class="cursor-pointer text-sm font-normal">
        Dopuszczalny brak elementu
    </Label>
</div>
