<script lang="ts">
    import PointsSelect from "./PointsSelect.svelte";
    import {createOdysejaQuery} from "$lib/queries";

    type ObjectiveBucket = {
        name: string;
        displayName: string;
        bucketsDisplay: string;
        buckets: number[];
    };

    interface Props {
        objectiveBucketName: string;
        value?: number | string | null;
        disabled?: boolean;
        label?: string;
    }

    let { objectiveBucketName, value = $bindable(), disabled = false, label }: Props = $props();

    let bucketsQuery = createOdysejaQuery<ObjectiveBucket[]>({
        queryKey: ['objective-buckets'],
        path: '/api/v1/form/objective-buckets',
    });

    let availableValues = $derived.by(() => {
        if (!bucketsQuery.data) return [];
        const bucket = bucketsQuery.data.find(b => b.name === objectiveBucketName);
        return bucket?.buckets || [];
    });
</script>

<!-- Below `lg` the shared judge-badge header is hidden, so each field
     has to name its own judge; from `lg` up the badge row does it. -->
<PointsSelect options={availableValues} bind:value {disabled} label={label ?? 'Punkty'} wideLabel="Punkty" placeholder="Punkty"/>
