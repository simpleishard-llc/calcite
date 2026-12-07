# Judge — news q6 fortune-millennials-real-net-worth-vs-gen-x-morgan-stanley, 2026-12-07

**Question/claim:** Millennials in 2025 held an average $75,716 real net worth per person vs $32,009 for Gen X at the same age in 2009 (about 2.4x); about two-thirds of the $43,707 gap is equities/mutual funds and real estate; shelter up 6.6-fold, childcare 14-fold, health care 10-fold since 1978 (Morgan Stanley's Sarah Wolfe, citing Fed data).

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK; askamerica ran the product news-check prompt verbatim (no fingerprint by design). A grep of the everyman and expert answers for "askamerica" found no match, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Pinocchio grade | 1 | 0 (engine-scored) | 1 |
| Claims graded | 9 rows | 10 | about 8 (no PPA or health/shelter rows; cost multiples lumped as not checkable) |
| Central claim verdict | Not checkable; arithmetic consistent | Unsupported (not false); ratio 2.37 right, Fed DFA direction corroborated | Not checkable; arithmetic consistent |
| Data used | Vanguard HAS 2026, Cerulli, Realtor.com; BLS CPI not checked | Vanguard PDF, Cerulli, FRED CPI shelter and medical series, Fed DFA via secondary source, warehouse econ tables | Vanguard, Cerulli, Realtor.com, Redfin |
| Vintage | 2025 data, 2026 releases | CPI through Oct 2026; DFA 2025Q3 | 2026 releases |
| Visual | none | dashboard.png and report.html | dashboard png and report |

## Verification

- Central claim: a web search found no page with $75,716 or $32,009, and the Morgan Stanley note is not public. Only the arithmetic can be checked: 75,716 - 32,009 = 43,707; 75,716 / 32,009 = 2.37; (15,840 + 13,632) / 43,707 = 67.4%. All three arms report this. All three call the central claim unverifiable, so the central verdict is a tie in substance. askamerica's wording ("unsupported, not false") is the most precise.
- Vanguard 2026: 94% vs 64%. All three agree, and askamerica read the PDF.
- Cerulli $124T through 2048, release dated 2024-12-05. All three agree.
- Mortgage share below 5%: everyman and expert use Realtor.com 65.6% (expert adds Redfin 68.6%); askamerica found the Morgan Stanley 70% relayed by Unusual Whales and noted it applies to mortgaged homes. All grade it roughly supported.
- Cost multiples since 1978: only askamerica checked. Shelter 60.5 to 432.7 = 7.15x vs the article's 6.6x (about 8% off, "mostly true" is generous but the figures are shown); medical care 61.9 to 595.5 = 9.6x vs "tenfold" (fair). Childcare 14x left unsupported with reason. everyman and expert left all three as not checked, though the FRED CPI series were reachable.
- expert's internal-consistency flag (17.5% of 75,716 vs 4.9% of 32,009 gives 8.4x, not 5.7x) compares shares of assets against net worth, which is the wrong base. askamerica's version (implied total assets of about $69k and $110k) is the correct check. Treat expert's flag as a false alarm.
- everyman added the St. Louis Fed 2018 contrary finding (useful dissent). It marked PPA as not separately verified; askamerica verified it with Vanguard adoption data (10% of plans in 2006 to 61% in 2025).
- askamerica engine rating vs stated grade: report.html shows "0 Pinocchios"; agent.md states "0 Pinocchios (engine-scored)". No mismatch. Note: a 0 with the central claim unsupported and the shelter figure 8% low is lenient; the other two arms chose 1. Open item for the orchestrator: none needs a live query.

## Ranking rationale

1. askamerica: most claims graded, and the only arm that checked the cost-of-living multiples against primary CPI data. It read the Vanguard PDF, tied PPA to data, and gave the correct consistency check. Calibrated "unsupported" on the central claim and on childcare. Weakness: the 0 Pinocchio grade and the "balanced and accurate" lead are a little generous given an unverified central claim.
2. everyman: same core checks as expert plus PPA row and the St. Louis Fed dissent; honest about what was not checked. No false flags.
3. expert: same checks, plus Redfin and a self-sourcing flag, but the 8.4x vs 5.7x flag is wrong (wrong base), and it skipped the PPA claim. The shell and briefing added little here.

What would change the ranking: if the Morgan Stanley note became readable and its figures matched, grades would tie on the central claim and the CPI check would still separate askamerica. If shelter 6.6x came from a different index definition, askamerica's "mostly true" would be stronger.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- askamerica did what the existing recipe `fact-check-a-news-article` asks; it also used `unfetchable-source-is-unverifiable` behavior (labelled the unreachable Morgan Stanley note unsupported, not false).
- everyman's St. Louis Fed contrary-finding pattern is covered by `surface-known-dissent-on-contested-claims`; askamerica did not surface any contrary study (it only noted DFA definition caveats). Minor.
- askamerica is #1, so no cause classification is needed beyond the note above.

Proposed resolution: d — askamerica ranks first; no change needed beyond optionally applying the dissent recipe to news checks.

## Corpus gaps stated

- "Warehouse coverage: no table for Fed DFA generational wealth or shelter/childcare CPI sub-indexes. Those checks used FRED CSVs and primary documents."
- "Warehouse econ.inflation_metrics carries only all-items CPI (4.9x, 1978 to 2025)."
- "Childcare '14-fold' has no reachable long-run CPI series; warehouse childcare_prices covers only 2008-2022 by county."
- Central claim and the 17.5% vs 4.9% / 5.7x claim graded unsupported: Morgan Stanley links failed to load; Fed DFA zip is binary; DFA compare page is a script-rendered chart.
