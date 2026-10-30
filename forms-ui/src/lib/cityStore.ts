import {get, writable} from 'svelte/store';
import {browser} from '$app/environment';
import {createOdysejaQuery} from '$lib/queries';

export type City = {
    id: number;
    name: string;
};

export const CITIES_QUERY_KEY = ['dashboardCities'];

const STORAGE_KEY = 'selectedCity';

// Cities the current user may work on.
export function createCitiesQuery() {
    return createOdysejaQuery<City[]>({
        queryKey: CITIES_QUERY_KEY,
        path: '/api/v1/dashboard/cities',
    });
}

export function findCity(cities: City[] | undefined, id: number | string | undefined): City | undefined {
    return cities?.find((city) => String(city.id) === String(id));
}

// The city in the URL wins, then the remembered one, then the only one there is.
export function resolveCity(cities: City[], urlCityId: string | undefined, remembered: City | null): City | null {
    return findCity(cities, urlCityId)
        ?? findCity(cities, remembered?.id)
        ?? (cities.length === 1 ? cities[0] : null);
}

// Remembers the last chosen city. The URL stays the source of truth; this only
// lets section roots and sidebar links resume where the user left off.
export const selectedCity = writable<City | null>(loadCity());

selectedCity.subscribe(persistCity);

// A no-op for the city already selected, so reactive callers don't loop.
export function selectCity(city: City | null) {
    if (!isSameCity(get(selectedCity), city)) {
        selectedCity.set(city);
    }
}

function isSameCity(a: City | null, b: City | null): boolean {
    return a?.id === b?.id && a?.name === b?.name;
}

function loadCity(): City | null {
    if (!browser) return null;
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (!raw) return null;
        return JSON.parse(raw) as City;
    } catch {
        return null;
    }
}

function persistCity(city: City | null) {
    if (!browser) return;
    if (city) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(city));
    } else {
        localStorage.removeItem(STORAGE_KEY);
    }
}
