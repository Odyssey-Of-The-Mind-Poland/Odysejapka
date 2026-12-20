/**
 * Enter-key navigation between score inputs.
 *
 * Inputs opt in with `data-nav` ("column" or "row") and, for column mode,
 * `data-nav-col`. Column mode walks down the inputs of the same column (one
 * judge) and, at the bottom, jumps to the top of the next column. Row mode just
 * follows document order (one team across all its fields, then the next team).
 */
export function focusNext(current: HTMLElement): boolean {
    const mode = current.dataset.nav;
    if (!mode) return false;

    const all = Array.from(document.querySelectorAll<HTMLElement>('[data-nav]'))
        .filter(el => !(el as HTMLInputElement).disabled && el.offsetParent !== null);
    const index = all.indexOf(current);
    if (index < 0) return false;

    let next: HTMLElement | undefined;
    if (mode === 'row') {
        next = all[index + 1];
    } else {
        const col = current.dataset.navCol;
        const sameCol = all.filter(el => el.dataset.navCol === col);
        next = sameCol[sameCol.indexOf(current) + 1];
        if (!next) {
            const cols = [...new Set(all.map(el => el.dataset.navCol))];
            const nextCol = cols[cols.indexOf(col) + 1];
            next = all.find(el => el.dataset.navCol === nextCol);
        }
    }
    if (!next) return false;
    next.focus();
    if (next instanceof HTMLInputElement) next.select();
    return true;
}

/** Keydown handler: Enter moves to the next score input instead of submitting. */
export function enterToNext(event: KeyboardEvent): boolean {
    if (event.key !== 'Enter' || event.isComposing) return false;
    event.preventDefault();
    focusNext(event.currentTarget as HTMLElement);
    return true;
}
