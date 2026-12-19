// Team scoring sheet. Data comes from TeamSheetPdfService (data.json); all numbers are already formatted.
// Colours are the forms-ui theme tokens (app.css).
#let d = json("data.json")
#let L = d.labels

#let primary = oklch(66%, 0.17, 56.7deg)
#let secondary = oklch(55.7%, 0.172, 254.9deg)
#let destructive = oklch(57.7%, 0.245, 27.3deg)
#let fg = oklch(14.5%, 0, 0deg)
#let muted-fg = oklch(50%, 0, 0deg)
#let muted = oklch(96.5%, 0, 0deg)
#let line-color = oklch(88%, 0, 0deg)

#set page(
  paper: "a4",
  margin: (x: 12mm, top: 11mm, bottom: 14mm),
  footer: text(size: 7.5pt, fill: muted-fg)[
    #d.cityName #h(1fr) #L.footer
  ],
)
#set text(font: "Ubuntu", size: 9.5pt, fill: fg, lang: "pl", hyphenate: false)
#set par(leading: 0.5em, spacing: 0.6em)

#let comment-line(r) = if r.comment != none [
  #linebreak()
  #text(size: 7.5pt, style: "italic", fill: muted-fg)[#L.comment: #r.comment]
]

#let score-cell(r, color) = table.cell(
  align: right + horizon,
  if r.muted { text(fill: muted-fg, style: "italic")[#r.score] }
  else { text(weight: "bold", fill: color)[#r.score] },
)

// Parts are lettered like on the paper form: D long-term, E penalties, F style.
#let part(letter, title, color, possible-label, received-label, rows, sum-label, sum) = block(breakable: false, {
  table(
    columns: (1fr, 36mm, 28mm),
    stroke: (x, y) => (bottom: 0.4pt + line-color),
    inset: (x: 5pt, y: 3.6pt),
    table.header(
      table.cell(fill: color, text(fill: white, weight: "bold", size: 9pt)[#letter. #upper(title)]),
      table.cell(fill: color, align: right + horizon, text(fill: white, weight: "medium", size: 7.5pt)[#possible-label]),
      table.cell(fill: color, align: right + horizon, text(fill: white, weight: "medium", size: 7.5pt)[#received-label]),
    ),
    ..rows.map(r => if r.section {
      (table.cell(colspan: 3, fill: muted, text(weight: "bold")[#r.name]),)
    } else {
      (
        table.cell(align: horizon)[#r.name#comment-line(r)],
        table.cell(align: right + horizon, text(size: 8pt, fill: muted-fg)[#r.possible]),
        score-cell(r, color),
      )
    }).flatten(),
  )
  v(3pt)
  align(right, {
    text(size: 8pt, weight: "bold")[#sum-label:]
    h(8pt)
    text(size: 13pt, weight: "bold", fill: color)[#sum]
  })
})

#let body = {
  // Header
  grid(
    columns: (1fr, auto),
    column-gutter: 8mm,
    align: (left + bottom, right + bottom),
    {
      text(size: 19pt, weight: "bold")[#d.teamName]
      linebreak()
      text(size: 9.5pt, fill: muted-fg)[
        #d.cityName #h(4pt) · #h(4pt) #L.problem #d.problem #h(4pt) · #h(4pt) #L.ageGroup #d.age
      ]
    },
    if d.performanceAt != "" {
      set text(size: 8.5pt, fill: muted-fg)
      [#L.performanceAt: #text(weight: "bold", fill: fg)[#d.performanceAt]]
      if d.performanceTime != "" [
        #linebreak()
        #L.duration: #text(weight: "bold", fill: fg)[#d.performanceTime #L.minutes]
      ]
    },
  )
  v(3pt)
  line(length: 100%, stroke: 1.6pt + primary)
  v(5pt)

  part("D", L.dt, primary, L.possiblePoints, L.receivedPoints, d.dt, L.sumDt, d.dtSum)
  v(11pt)
  part("E", L.penalties, destructive, L.possiblePenalty, L.givenPenalty, d.penalties, L.sumPenalties, d.penaltySum)
  v(11pt)
  part("F", L.style, secondary, L.possiblePoints, L.receivedPoints, d.style, L.sumStyle, d.styleSum)
}

// One page, always: if the content is taller than the page it is scaled down to fit.
#layout(size => context {
  let m = measure(width: size.width, body)
  if m.height > size.height {
    scale(size.height / m.height * 100%, origin: top + left, reflow: true, body)
  } else {
    body
  }
})
