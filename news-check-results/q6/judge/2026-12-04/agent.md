# Judge — news q6, Illinois Policy "Illinois public pensions ranked worst-funded in country" (2026-12-02), 2026-12-04

**Question/claim:** Fact-check Illinois Policy's reading of Equable's 2026 report. The claims: Illinois pensions are 57.1% funded, worst among states and below the national low of the Great Recession; unfunded obligations equal 18.19% of state GDP, worst and more than 2 points above Mississippi; four of five state systems are among the 10 worst-funded plans; all four Chicago city systems are in the bottom 10; SURS 45% DC uptake; Tier 2 and the 2015 Supreme Court ruling. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Everyman and expert used composed prompts with both fingerprint markers; askamerica ran the production news-check prompt verbatim.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 | 1 | 1 |
| 57.1% funded, worst | mismatch: Equable says 56.3-56.4% | mostly true: Equable 56.3%, 0.4 pt below NJ; the warehouse PPD ranks Kentucky lowest (54.9%) and Illinois second | Illinois lowest; 57.1% not found (56.3 / 56.4 / 53.5% on different pages) |
| 18.19% of GDP, >2 pts above MS | not checkable | unsupported: own recompute 16.3% vs 15.2% | true: Equable GDP page shows 18.2% vs 16.0% |
| Four of five state systems in bottom 10 | not checked | partially false: three in the bottom 10 | not confirmed: three in Equable's bottom 15 |
| GARS second-worst | not checkable | unsupported (ILGA TLS errors) | 26.5% funded, second-worst among state plans only |
| Omitted context | national funding best since 2007 | mixed vintages; 45 states improved; Moody's second factor | NJ margin slim and lower in 2025; national 85% best since 2009 |
| Visual | none | report.html, dashboard.png | agent-report.html, agent-dashboard.png |

## Verification

The arms disagree on one claim: debt as a share of GDP. Expert found Equable's own GDP page, which shows Illinois at 18.2% and Mississippi at 16.0%. That supports the article's claim to rounding and its "more than 2 points" margin. Askamerica could not read the chart (an image), so it rebuilt the ratio from Equable's 2026 unfunded dollars over BEA 2025 GDP. It reached 16.3% vs 15.2% and graded the claim unsupported. It noticed in its own framing notes that the chart is labelled 2025 while the funded ratios are 2026, but it built its recompute on the 2026 numbers anyway. That vintage mismatch is its one real error, and it made the article look weaker than it is.

Askamerica's cross-check against the warehouse's Public Plans Database (Kentucky 54.9%, Illinois 55.8%) is a useful independent point that neither unaided arm found: "worst" depends on the source.

Claim shape: the piece is Illinois Policy's own reading of the report, with no quoted third party, so all claims are `author_claims`. Compliant. Engine rating (1) matches the summary.

Gap audit: the GARS claim failed on an ILGA fetch, and GARS is outside the Public Plans Database's scope. It is a single small plan, not a missing public dataset. Nothing filed.

## Ranking rationale

1. **expert** — found the primary figure for the GDP claim, the GARS funded ratio, and the full Chicago ranks, and its one unconfirmed figure (57.1%) is the same one everyone missed.
2. **askamerica** — the independent PPD cross-check and a sharper framing analysis, but it downgraded a true claim on a recompute that mixed vintages.
3. **everyman** — the right tier and a reasonable grade, from summaries, with most claims unchecked.

What would change it: if askamerica had built the recompute on the 2025 figures its own notes identified, it would likely have matched Equable's chart, and the two would be level or reversed.

## Severity invariant

askamerica ranks above everyman. Not triggered.

## Resolution (askamerica not #1)

No data gap caused this loss. The warehouse held what askamerica needed (PPD funded ratios, BEA GDP), and the miss is a vintage-matching error the server's article-check instructions already cover ("check at the same measure, unit and period"). That makes this the first observed instance of the instruction being skipped, not a missing instruction. No change made today. If it recurs, tighten the article-check recipe so that a recompute must use the vintage the source labels.

## Recipe check

Nothing new beyond the note above.
