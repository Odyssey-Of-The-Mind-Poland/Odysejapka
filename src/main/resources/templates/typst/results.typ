// Final results: one page per problem and age group. Data comes from ResultsPdfService (data.json).
#let d = json("data.json")

#let primary = oklch(66%, 0.17, 56.7deg)
#let secondary = oklch(55.7%, 0.172, 254.9deg)
#let destructive = oklch(57.7%, 0.245, 27.3deg)
#let fg = oklch(14.5%, 0, 0deg)
#let muted-fg = oklch(50%, 0, 0deg)
#let muted = oklch(96.5%, 0, 0deg)
#let line-color = oklch(88%, 0, 0deg)

#set page(
  paper: "a4",
  margin: (x: 12mm, top: 14mm, bottom: 16mm),
  footer: context text(size: 8pt, fill: muted-fg)[
    #d.contestName #h(1fr) str. #counter(page).display() #h(1fr) WYNIKI
  ],
)
#set text(font: "Ubuntu", size: 9pt, fill: fg, lang: "pl", hyphenate: false)
#set par(leading: 0.45em, spacing: 0.5em)

#let head(t) = table.cell(align: right + horizon, text(fill: white, weight: "medium", size: 8pt)[#t])

#for (i, g) in d.groups.enumerate() {
  if i > 0 { pagebreak() }
  text(size: 15pt, weight: "bold")[Problem #g.problem: #g.problemName]
  h(1fr)
  text(size: 11pt, fill: muted-fg)[Grupa wiekowa #text(weight: "bold", fill: fg)[#g.division]]
  v(2pt)
  line(length: 100%, stroke: 1.6pt + primary)
  v(6pt)

  let cols = if g.showWeight { (11mm, 1fr, 20mm, 14mm, 15mm, 13mm, 15mm, 20mm) } else { (11mm, 1fr, 20mm, 15mm, 13mm, 15mm, 20mm) }
  let weight-head = if g.showWeight { (head[Udźwig],) } else { () }
  let span = cols.len()

  table(
    columns: cols,
    stroke: none,
    inset: (x: 4pt, y: 3pt),
    table.header(
      table.cell(fill: primary, align: horizon, text(fill: white, weight: "bold", size: 8pt)[M-ce]),
      table.cell(fill: primary, align: horizon, text(fill: white, weight: "bold", size: 8pt)[Placówka]),
      table.cell(fill: primary)[],
      ..weight-head.map(c => table.cell(fill: primary, c.body)),
      table.cell(fill: primary, head[Problem].body),
      table.cell(fill: primary, head[Styl].body),
      table.cell(fill: primary, head[Spontan].body),
      table.cell(fill: primary, head[Suma / Karne].body),
    ),
    ..g.teams.map(t => {
      let accent = if t.winner { secondary } else { fg }
      let strong = if t.winner { "bold" } else { "regular" }
      let bottom = (bottom: 0.4pt + line-color)
      let num(x, c: fg) = table.cell(align: right + horizon, text(fill: c)[#x])
      let top-cells = (
        table.cell(rowspan: 2, align: horizon, stroke: bottom, text(fill: accent, weight: "bold", size: 11pt)[#t.place#if t.ranatra [ \ #text(size: 7pt, fill: primary)[\[RF\]]]]),
        table.cell(align: horizon, inset: (x: 4pt, top: 3pt, bottom: 0pt), text(fill: accent, weight: strong)[#t.team]),
        table.cell(align: right + horizon, inset: (x: 4pt, top: 3pt, bottom: 0pt), text(size: 8pt)[Przeliczone:]),
      )
      let bottom-cells = (
        table.cell(align: horizon, stroke: bottom, inset: (x: 4pt, top: 0pt, bottom: 3pt), text(fill: if t.winner { secondary } else { muted-fg }, weight: strong, size: 8pt)[#t.city]),
        table.cell(align: right + horizon, stroke: bottom, inset: (x: 4pt, top: 0pt, bottom: 3pt), text(size: 8pt, fill: muted-fg)[Surowe:]),
      )
      let weight-top = if g.showWeight { (num(t.balsaScore),) } else { () }
      let weight-bottom = if g.showWeight { (table.cell(align: right + horizon, stroke: bottom, text(fill: muted-fg)[#t.weightHeld]),) } else { () }
      let bn(x, c: muted-fg) = table.cell(align: right + horizon, stroke: bottom, text(fill: c, size: 8.5pt)[#x])
      (
        ..top-cells, ..weight-top,
        num(t.longTerm), num(t.style), num(t.spontaneous),
        table.cell(align: right + horizon, text(weight: "bold")[#t.total]),
        ..bottom-cells, ..weight-bottom,
        bn(t.rawLongTerm), bn(t.rawStyle), bn(t.rawSpontaneous),
        bn(t.penalty, c: if t.hasPenalty { destructive } else { muted-fg }),
      )
    }).flatten(),
  )
}
