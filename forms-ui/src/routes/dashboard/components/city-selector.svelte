<script lang="ts">
    import * as Select from '$lib/components/ui/select/index.js';
    import {createCitiesQuery, findCity, selectCity, selectedCity} from '$lib/cityStore';
    import {goto} from '$app/navigation';
    import {page} from '$app/state';
    import {sameTabInCity} from '../navigation/sections';

    let citiesQuery = createCitiesQuery();

    let cities = $derived([...(citiesQuery.data ?? [])].sort((a, b) => a.name.localeCompare(b.name)));

    let currentValue = $derived($selectedCity ? String($selectedCity.id) : undefined);

    function handleValueChange(value: string | undefined) {
        const city = findCity(cities, value) ?? null;
        selectCity(city);
        const target = city && sameTabInCity(page.route.id, city.id);
        if (target) goto(target);
    }
</script>

<div class="pb-2">
    <Select.Root type="single" value={currentValue} onValueChange={handleValueChange}>
        <Select.Trigger class="w-full">
            {$selectedCity?.name ?? 'Wybierz miasto...'}
        </Select.Trigger>
        <Select.Content>
            {#each cities as city (city.id)}
                <Select.Item value={String(city.id)} label={city.name}>
                    {city.name}
                </Select.Item>
            {/each}
        </Select.Content>
    </Select.Root>
</div>
