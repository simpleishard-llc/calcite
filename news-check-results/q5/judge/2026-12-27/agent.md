# Judge — news q5, 2026-12-27

**Question/claim:** Fact-check of "Minnesota sets record for new business applications in 2026" (The Center Square, on southernminn.com). Central claim: Minnesotans filed more than 73,500 business applications through November 2026, a record and up 71% since 2019.

Rank: [askamerica, everyman, expert]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.

A search of the everyman answer, the expert answer and the expert report for "askamerica" returned nothing. Neither unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 2 Pinocchios |
| Claims graded | 15, plus 5 quote rows | 17 | 20 |
| Central claim | True | True | True (through November) |
| "Steady growth, not a spike" | Misleading | Mostly true | Misleading |
| Data | BFS data file, FRED, release | Warehouse BFS table, BFS CSV, Stan Ventures workbook, SS-4 | BFS monthly CSV, release, population estimates |
| Window | Jan–Nov, not seasonally adjusted; some adjusted monthly levels | Jan–Nov, 2005–2026, not adjusted; adjusted monthly levels in report | Jan–Nov, 2005–2026, not adjusted only |
| Visual | None | Dashboard and report | Dashboard and report |

## Verification

**Central claim.** I downloaded Census `bfs_monthly.csv` and recomputed. Minnesota Jan–Nov 2026 is 73,504, against 68,484 in 2025 and 42,954 in 2019 (+71.1%). It is the highest Jan–Nov total from 2005 to 2026. This supports the "true" verdict in all three arms. 41 of 50 states are at a record, Minnesota is 39th in growth over 2025 and 30th since 2019. These match the arms that state them. The planned-wage (5,388) and corporation (3,279) series are at their lowest Jan–Nov values since 2005, as claimed.

**The "spike" finding.** Census months hold four or five whole weeks (`month_date_table.csv`). September 2026 has five weeks and September 2025 had four. October 2026 has four and October 2025 had five. Jan–Nov 2026 has 47 weeks and 2025 had 48. Unadjusted month-group comparisons are therefore distorted.

| Minnesota, 2026 vs 2025 | Not adjusted | Seasonally adjusted |
|---|---|---|
| Oct–Nov | −16.6% | −6.4% |
| Jan–Nov without Jul–Sep | +0.5% | +5.7% |
| Jul–Sep share of the gain | 95% | 54% |
| Aug–Sep share of the gain | 85% | 46% |

- The August–September rise is real in the adjusted data (about 8,300 a month, against about 6,200–6,600 before it).
- The record does not depend on it. With August–September held at 2025 levels, the adjusted total is 70,748 and the unadjusted total 69,251, both above 2025.
- **expert:** the "95%", "up 0.5%" and "−16.6%" figures are arithmetically right but wrong as evidence. The five-week month is never mentioned. These figures are the summary's first bullet, a headline tile on the dashboard and a main ground for the second Pinocchio. The answer also explains the October drop by a high October 2025 without saying that month had five weeks.
- **everyman:** the same flaw in "85%", "+34%" and "−17%". The adjusted levels it also quotes (8,300, then 6,100–6,200) are correct, which limits the damage.
- **askamerica:** `report.html` states the four- and five-week distortion, the 47 against 48 weeks, and the adjusted August–September jump. It is the only arm that handles this correctly. Its `agent.md` leaves the jump out, which is a real omission in the short answer.

The quote's "steady growth" follows "three of the last four years", so it reads as a multi-year claim. On that reading "mostly true" is better supported than "misleading".

**Other checks.**
- **"CEO and co-founder".** askamerica has no row for this claim. everyman graded it "CEO supported; co-founder unconfirmed", which is well calibrated. expert graded it True while quoting "Founder & CEO" with a separate person as co-founder. That evidence does not show the grade.
- **"Highest since 2005".** everyman and expert say the wording can imply 2005 was higher. askamerica graded it True with no note. The point is minor.
- **Stan Ventures analysis.** askamerica found the company's workbook through a Lane Report link and read it. everyman and expert said they found no published copy. I did not open the workbook.
- **Projected employer formations across years.** askamerica's 2005 cell (5,218) is the `BF_PBF4Q` model value, as its "Projected" label says. An actual count exists for that year (7,168, also the value in the spliced `BF_SBF4Q` series, which is the one meant for comparisons across years). everyman and expert use the actual values for earlier years. everyman labels the whole row "Projected", although its 2019 value (3,768) is an actual count. Its "about 5%" rise is the spliced comparison; projection to projection (3,337 to 3,968) is about 19%. No claim verdict depends on this.
- **"From corporations".** The series is high-propensity applications from corporations. askamerica and everyman drop "high-propensity" from the label. expert labels it correctly.
- **Not verified by me:** expert's per-resident figures and 40th rank.

**askamerica rating match.** `report.html` says "One Pinocchio" in its summary, which matches `agent.md`. The engine computes Honesty and Bias scores, not a Pinocchio grade (author 100, speaker 75). There is no grade mismatch. The speaker's "Bias +100/100 — very biased" label is harsh next to a one-Pinocchio summary with three "mostly true" and one "partially false".

**Possible over-grading.** askamerica's "partially false" on "each one is a Minnesotan deciding to take the leap" rests on the other reasons listed on Form SS-4. everyman ("overstated") and expert ("unsupported") reach a similar result. None is stated as more than the evidence allows by a wide margin.

## Ranking rationale

1. **askamerica.** The central verdict is right and the grade of 1 fits accurate numbers with framing gaps. It gives the employer-type decline, the national comparison, the source's line of business and the workbook check. Its report is the only product here that reads the monthly pattern without the calendar error. Faults: no CEO/co-founder row, no note on "since 2005", a 2005 model projection shown where an actual count exists, and a short answer that drops the August–September jump.
2. **everyman.** Accurate, compact, catches the co-founder gap and the wording slip. It shows the employer-type decline clearly. Its concentration figures overstate the spike and the Oct–Nov fall (−17%), and drive its "Misleading" grade on the quote. Its November figure (12% below November 2025) is sound, since both months have four weeks (−11.6% adjusted and unadjusted). That drop is real, and askamerica's `agent.md` does not mention it.
3. **expert.** The widest coverage, with per-resident rates, the January 2026 redefinition and the IRS outage caveat. Its leading new finding is mostly a calendar artifact, it pushes the grade to 2 partly on that, and it grades the co-founder claim True against its own evidence.

**What would change the ranking.** everyman would pass askamerica if only the short `agent.md` answers were judged and the missing co-founder row and August–September jump were weighted above the calendar handling. expert would move to the top if its monthly split had used the seasonally adjusted series.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **Worth teaching (from the errors in everyman and expert).** Before calling a gain or fall concentrated in some months, allow for Census's four- and five-week months. askamerica reached this itself. A grep of `recipes.json` for "business formation", "business application", "seasonally adjusted", "whole weeks" and "trading day" showed no line about this trap. `fact-check-a-news-article` is the existing recipe that was served.
- **Optional recipe text (process only).** For any sub-year comparison on `econ.business_formation_statistics`: filter `seasonally_adjusted = true`, or divide by weeks per month, before comparing months or month groups. Use unadjusted values only for same-window totals. For formations compared across years use `series_code = 'BF_SBF4Q'` or `'BF_SBF8Q'`, not the `BF_PBF` series. `BA_CBA` and `BA_WBA` are high-propensity subsets, so label them that way.
- **From everyman and expert.** Test a "CEO and co-founder" style title as its own claim. The existing fact-check recipe is the place for it.
- **Open items for the orchestrator (live checks).** `calls.jsonl` shows `describe_table` returning no columns for this table and a declared window of 2002–2024 against loaded 2004–2026 (defect filed at seq 41). Two queries also timed out (seq 14 and 15). I could not run live queries.

Proposed resolution: d — askamerica ranked first, so no cause needs fixing for the rank; the calendar and spliced-series notes above are optional additions.

## Corpus gaps stated

None. askamerica reported no missing table or coverage gap and graded no claim "not checkable here". Its stated limits were: "The data do not say why planned-wage filings fell", Stan Ventures' site returned HTTP 403, and "whether they were spoken as printed was not tested". None of these is a warehouse gap.
