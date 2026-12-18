export function declineWord(word: string, n: number, nounCase?:
    "NOMINATIVE" | "GENITIVE" | "DATIVE" | "ACCUSATIVE" | "INSTRUMENTAL" | "LOCATIVE"): string {
    switch (word) {
        case "sekunda":
            if (nounCase === "ACCUSATIVE") return determineDeclension("sekundę", "sekundy", "sekund", n);
            return determineDeclension(word, "sekundy", "sekund", n);
        case "minuta":
            return determineDeclension(word, "minuty", "minut", n);
        case "wpis":
            return determineDeclension(word, "wpisy", "wpisów", n);
        case "punkt":
            return determineDeclension(word, "punkty", "punktów", n);
        case "każda":
            if (nounCase === "ACCUSATIVE") return determineDeclension("każdą", "każde", "każde", n)
            return determineDeclension("każda", "każde", "każde", n)
        case "napoczęta":
            if (nounCase === "ACCUSATIVE") return determineDeclension("napoczętą", "napoczęte", "napoczęte", n)
            return determineDeclension("napoczęta", "napoczęte", "napoczęte", n)

        default: return word;
    }
}

function determineDeclension(wordSingular: string,
                                     wordNomPlural: string,
                                     wordGenPlural: string,
                                     n: number): string {
    if (n === 1) return wordSingular;
    else if (n % 10 >= 2 && n % 10 <= 4 && !([12, 13, 14].includes(n))) return wordNomPlural;
    else return wordGenPlural;
}