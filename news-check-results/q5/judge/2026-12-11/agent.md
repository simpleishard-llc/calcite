# Judge — news q5 bridge-michigan-certificates-below-hs-grad-wages, 2026-12-11

**Question/claim:** Bridge Michigan (2026-12-10): 38% of Michigan's 144 certificate programs pay below the $32,989 high school median, per the HEA Group / Open Campus Certificate Earnings Explorer.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md fingerprints OK; askamerica used the product's own news-check prompt verbatim (no fingerprint applies). Grep of the everyman and expert answers for "askamerica": no hits, so neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | Web pages only; could not open the explorer workbook | Downloaded Open Campus workbook via fetch; census.acs_earnings_by_education; econ.state_wages (BLS QCEW) | Downloaded workbook, computed on it with a shell; BLS, Lumina, Detroit Chamber |
| Vintage | Explorer 6.9.26; QCEW 2025 | Workbook 6.9.26; ACS 2024; QCEW 2021-2025 | Workbook 6.9.26; BLS Q3 2025 |
| Central claim (38% of 144) | "Not checkable here" | "Mostly true"; share relayed, not recomputed | TRUE: 55/144 = 38.2%, national 1,626/5,592 = 29.1% |
| Overall grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 11 rows (6 not checkable, 1 not checked) | 19 in claims.json | about 11 |
| Key catches | $61,000 likely dated; 5,592 vs "6,000"; framing caveats | Cosmetology range wrong; $61,000 stale (70,824 in 2025); installer caption (only 2 of 5 programs exceed $100k); Larkins $49,920; $168k vs $167,092 | Cosmetology $17,689-$30,029; $167,092 max; 144 rows are 41 fields x 65 institutions; 59.9% of completers are in below-benchmark programs |
| Visual | none | dashboard.png, report.html | agent-dashboard.png, agent-report.html |

## Verification

Central claim. The article text (fetched) reads "38% of the 144 certificate programs ... less than $32,989". Only expert reproduced it from the dataset (55 of 144 = 38.2%, all rows carry benchmark 32,989). I did not re-download the workbook. Expert's recomputation, with the CSV in its directory, supports "true" and is the only arm with direct evidence. askamerica's "mostly true" rests on the tool's own relay and on the correct point that rows are institution-by-field offerings. everyman graded it not checkable, which is a calibrated but empty answer given the workbook is public.

Cross-arm numbers:
- Cosmetology: askamerica says minimum $17,689 (Bayshire); expert says $17,689-$30,029. Both agree the article's $17,071 belongs to sales merchandising and $31,535 to a bodywork program. everyman could not check.
- Top wage: askamerica and expert both give $167,092, not "upward of $168,000". Two six-figure programs (Lansing $167,092, Alpena $126,578) agree.
- $61,000 average wage: askamerica $61,672 (2021), $68,276 (2024), $70,824 (2025) from econ.state_wages; expert about $68,800 from the Q3 2025 weekly wage; everyman about $69,000-$74,000. All agree it is stale. askamerica's is the most precise and warehouse-sourced.
- 5,592 programs vs "roughly 6,000": all three agree.
- Medical assistant $22,498-$38,728: askamerica and expert confirm.
- "$38,874 average": the article says "the average earns $38,874". askamerica graded it "unsupported" (could not enumerate rows); expert did not address it; everyman called it confusing. No arm resolved it. A stronger arm would compute the mean from the workbook.
- "Four of 53 community college certificates are below the median — cosmetology and medical assistant": the article does say four and names two fields. askamerica graded it "unsupported" and noted the mismatch; everyman noted the tension; expert matched 55 rows and called it roughly right (medium confidence).
- askamerica's installer-caption catch (only 2 of 5 Michigan installer programs exceed $100,000; the article says "fetching more than $100,000") is unique and substantive.
- Stale or wrong-table check: askamerica used econ.state_wages (QCEW annual averages, current to 2025) and the right ACS table. It also raised ACS 2024 HS median earnings of $37,777 as a different measure, correctly labelled as such.

askamerica claims.json vs agent.md: report.html summary says "Rating: 1 Pinocchio"; agent.md says "Rating: 1 Pinocchio". No mismatch. claims.json has 19 claims: 4 true, 6 mostly true, 3 partially false, 4 unsupported, 2 not checkable here. 1 Pinocchio is a fair reading.

Penalties. everyman graded nothing true or false without evidence, but missed the cosmetology and installer errors because it could not open the data. askamerica's "unsupported" grades on $38,874 and the community-college count are honest but avoidable. No arm graded a claim on no evidence.

Open item for the orchestrator: none needed from the warehouse. The warehouse has no table holding this workbook.

## Ranking rationale

1. expert. It reproduced the central 38% and the 29% national share from the primary dataset, found the 144-rows-are-offerings point, and added a graduate-weighted view (59.9% of completers are in below-benchmark programs) that changes the meaning of "4 in 10". It caught the cosmetology error and the top-wage rounding. It missed the installer-caption overreach and left $38,874 unaddressed, and its coverage of the quotes is thin.
2. askamerica. Broadest claim coverage (19), the most error catches (cosmetology, stale wage with exact figures, installer caption, Larkins arithmetic), warehouse use where it fit (QCEW, ACS), and calibrated "not recomputed" labels. It lost to expert because the headline figure was left as a relay, not recomputed, even though it had the workbook open.
3. everyman. Could not open the workbook, so most numeric claims were "not checkable here". Its framing caveats are good, but it found no article error beyond the dated wage.

What would change the ranking: if askamerica had counted the Michigan rows below $32,989 from the workbook, it would likely take first place on coverage and unique catches. If expert's 55/144 did not reproduce from the file, expert would drop.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Pattern worth teaching: when the claim rests on a public spreadsheet the article's tool publishes, download it through the fetch tool and recompute the headline share and the quoted ranges from the rows, instead of relaying the tool. askamerica's own calls show it pulled the sheet three times with `find` filters but never counted rows. The existing recipe `fact-check-a-news-article` was served and covers the process; it does not say to recompute a headline share from a published dataset. The scorecard tables the orchestrator named (edu.college_scorecard_programs, edu.field_of_study_roi) were not searched for or queried: calls.jsonl has no mention of either, and the catalog searches were about HS earnings, QCEW and Certificate Explorer text. They are not the same measure (federal-aid-recipient cohorts, different benchmark) so they would be a cross-check, not a replacement.

Cause classification: (d) mostly. Expert had a shell and counted rows in a 5,592-row sheet; askamerica's fetch tool filters but does not aggregate. A smaller part is (b): a recipe step for cross-checking program-level pay claims against edu.college_scorecard_programs / edu.field_of_study_roi.

Proposed resolution: d — expert simply had a shell to count rows in the workbook; optionally add a step to `fact-check-a-news-article` to cross-check program-earnings claims against edu.college_scorecard_programs and edu.field_of_study_roi.

## Corpus gaps stated

- "The Michigan rows could not be enumerated through the fetch tool, so the average was not recomputed; nothing read states $38,874." (claim graded "unsupported")
- Community-college claim ("53 ... four below"): "I could not recompute this." (graded "unsupported")
- 38% of 144 and national 30%: "relays of the tool", "Not recomputed".
- Lumina 6% and 45.6%: "Lumina's Michigan pages render no values to the fetch tool"; checked only by the 51.6% sum.
- BLS chart page and donation page: "returned HTTP 403".
- Quotes by Itzkowitz and Reichlin Cruse: "Opinion quotes, not checkable"; Goodenow pay history: "no published source".
- No claim was graded "no table" or "not in the warehouse". The warehouse catalog was searched for the Certificate Explorer and returned nothing usable; the scorecard tables were not tried.
