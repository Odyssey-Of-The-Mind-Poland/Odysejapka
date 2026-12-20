<script lang="ts">
    import PointsCombobox from "./PointsCombobox.svelte";
    import {createOdysejaQuery} from "$lib/queries";

    type SubjectiveRange = {
        name: string;
        displayName: string;
        foDisplay: string;
        frDisplay: string;
        foRanges: {
            min: number;
            max: number;
        };
        frValues: {
            values: number[];
        };
    };

    interface Props {
        subjectiveRangeName: string;
        isFo: boolean;
        value?: number | string | null;
        disabled?: boolean;
        label?: string;
        navColumn?: string;
    }

    let { subjectiveRangeName, isFo, value = $bindable(), disabled = false, label, navColumn }: Props = $props();

    let rangesQuery = createOdysejaQuery<SubjectiveRange[]>({
        queryKey: ['subjective-ranges'],
        path: '/api/v1/form/subjective-ranges',
    });

    let availableValues = $derived.by(() => {
        if (!rangesQuery.data) return [];
        const range = rangesQuery.data.find(r => r.name === subjectiveRangeName);
        if (!range) return [];

        if (isFo) {
            const values: number[] = [];
            for (let i = range.foRanges.min; i <= range.foRanges.max; i++) {
                values.push(i);
            }
            return values;
        } else {
            return range.frValues.values;
        }
    });
</script>

<!-- Below `lg` the shared judge-badge header is hidden, so each field
     has to name its own judge; from `lg` up the badge row does it. -->
<PointsCombobox options={availableValues} bind:value {disabled} label={label ?? 'Punkty'} wideLabel="Punkty" placeholder="Punkty" {navColumn}/>
