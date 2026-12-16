<script lang="ts">
    import * as Select from "$lib/components/ui/select/index.js";

    let {value = $bindable()}:
        {value?: number | string | null;}
        = $props();

</script>

<div class="flex flex-col gap-1">
  <span class="text-[10px] text-muted-foreground leading-none">Wartość</span>
  <Select.Root type="single">
    <Select.Trigger class="w-full h-10 text-sm lg:w-22 lg:h-8" disabled={true}>
      {value ?? '0'}
    </Select.Trigger>
  </Select.Root>

</div>
