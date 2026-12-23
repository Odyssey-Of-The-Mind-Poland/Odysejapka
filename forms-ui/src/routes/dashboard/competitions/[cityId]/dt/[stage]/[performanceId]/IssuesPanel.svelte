<script lang="ts">
	import { issueLabel, type Issue, type TeamSheet } from '$lib/utils/form-results';

	let {
		missing,
		errors,
		sheet,
		onSelect
	}: {
		missing: Issue[];
		errors: Issue[];
		sheet: TeamSheet;
		onSelect: (issue: Issue) => void;
	} = $props();

	let lists = $derived(
		[
			{
				title: 'Do uzupełnienia',
				issues: missing,
				color: 'border-blue-500/40 bg-blue-500/5 text-blue-700 dark:text-blue-300'
			},
			{
				title: 'Błędy',
				issues: errors,
				color: 'border-destructive/40 bg-destructive/5 text-destructive'
			}
		].filter((list) => list.issues.length > 0)
	);
</script>

<!-- On a phone the lists would take the whole screen; the "Zostało" button does the job there. -->
{#if lists.length > 0}
	<div class="hidden items-start gap-4 sm:grid {lists.length > 1 ? 'sm:grid-cols-2' : ''}">
		{#each lists as list (list.title)}
			<div class="rounded-xl border p-4 {list.color}">
				<h2 class="mb-2 text-sm font-semibold">{list.title} ({list.issues.length})</h2>
				<ul class="flex max-h-48 flex-col gap-1 overflow-y-auto text-sm">
					{#each list.issues as issue}
						<li>
							<button
								type="button"
								class="cursor-pointer text-left hover:underline"
								onclick={() => onSelect(issue)}
							>
								<span class="font-medium">{issueLabel(issue, sheet)}</span> – {issue.message}
							</button>
						</li>
					{/each}
				</ul>
			</div>
		{/each}
	</div>
{/if}
