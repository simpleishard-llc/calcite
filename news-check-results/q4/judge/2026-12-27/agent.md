# Judge — news q4, 2026-12-27

**Question/claim:** Fact-check https://medicaldaily.com/rural-families-long-drives-hospital-maternity-closures-482740. Central claim: 301 US counties lost hospital obstetric care between 2010 and 2024, 228 of them rural, fourteen in Minnesota.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
Neither the everyman answer nor the expert answer or report mentions askamerica. No unaided arm leans on askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 28 rows | 28 rows (report scores 23 of them) | about 22 rows, several bundled |
| Central claim | 301 true; 228 "supported", not seen on a primary page; 14 "misleading" | 301 true; 228 true on MPR only; 14 "mostly true" | 301 and 228 confirmed; 14 "wrong unit" |
| Data and window | UMN hospital report 2010-2024, Gateway summary, MPR | UMN county file 2010-2024, hospital report, MPR; warehouse RUCC codes and hospital list | UMN state-by-state chartbook (archive copy), hospital report, 2010-2023 county file, MPR |
| North Dakota 2010 baseline | missing | 80% to 84% | 80% to 84%, with 3 lost and 1 gained |
| Visual | none | North Dakota 2010 vs 2024 bar chart, claim table | dashboard board |

## Verification

I checked the central claim against UMN's own files.

- **301 and 228:** the November 2026 state-by-state chartbook, page 6, prints "301 (228 rural) of 3,144 counties (9.6%) lost all hospital-based obstetric services". The claim is true. Expert's "confirmed" is right. Everyman and askamerica reach the right verdict but rest 228 on MPR News, and both say so.
- **14:** in the UMN county file, Minnesota had 23 counties without hospital obstetrics in 2010 and 37 in 2024. 14 lost it and none gained it.
- **29:** the hospital-level report gives Minnesota 131 hospitals, 22.1% of which lost services, about 29. All three arms have this.
- **Reading of "Fourteen of the closures":** the sentence directly follows one about 301 counties that lost care, so "closures" refers to county losses and the figure is right. The wording is loose. This supports askamerica's "mostly true" most closely. Everyman's "misleading" is harsh. Expert goes furthest: "wrong as worded", "understated by about half" in its headline, and "the main error".
- **North Dakota:** the county file gives 40 of 53 counties without services in 2010 and 42 in 2024, consistent with both arms' rural figures. Askamerica's by-hospital figures (64.4% never had, 6.7% lost) match Table 1 of the hospital report.
- **Rolette County:** the county file shows hospital obstetrics every year 2010-2024. Expert used the older 2010-2023 file for this one point, which makes no difference to the result.
- **Links:** the article's HTML confirms all three link errors askamerica reported. "drove 160 miles each way" points to a Wyoming birth story, "stop deliveries in Luverne" to a Maine hospital story, and "rural obstetrics fellowship" to a Wyoming funding story. Everyman and expert missed all three.
- **Expert's drive estimate:** the public router does return about 176 miles and 3.35 hours. That speed looks slow for this route, and expert states that it does not reproduce 2.5 hours. It is a weak check and adds doubt to the family's account without good grounds.
- **Private medical events:** everyman and expert mark the infection and sepsis as not checkable. Askamerica grades them "True (relay)". The relay label is honest about the method, but the grade says more than any evidence can.
- **Askamerica report vs answer:** the report summary says 1 Pinocchio, matching `agent.md`. The engine scores shown are "Honesty 93/100" and "Bias +50/100", and the title calls the article's claims "biased and mostly accurate, with misleading framing". The "biased" label is much stronger than the body supports. In `claims.json` only two claims carry `errs: toward_thesis`, and both are graded "mostly true".

Every headline number I checked appears in a primary source. I found no fabricated figure and no open item that needs a live warehouse query.

## Ranking rationale

**1. expert.** It is the only arm that confirmed 228 from the primary chartbook. It shows the North Dakota gap mostly predates 2010, adds the Belcourt and Minot context, and marks the private events as not checkable. Faults: the Minnesota point is overstated and leads the answer; the router estimate is weak; it bundles claims, has no separate row for the headline, and missed the three wrong links.

**2. askamerica.** It has the best grade on the Minnesota figure, the widest set of findings (three wrong links, MPR's own slip about South Dakota, the 2010 baseline, the county-file reproduction of 84%). Faults: 228 rests on a secondary source although the primary states it; the sepsis account is graded true; the "biased" title overreaches; the summary opens with "closure figures hold up" and leaves the county-versus-hospital point to a later section.

**3. everyman.** A clear, short answer with the right grade, the fellowship and Minnesota points, a good handling of the private events, and the only arm to note that Medicaid payment rates were left out as a cause. It misses the North Dakota baseline and the wrong links, rests 228 and 84% on secondary reporting, and calls the Minnesota figure misleading.

Askamerica sits above everyman on evidence: it read the county file, gave the 2010 baseline and caught the link errors. Everyman's better handling of the medical claims does not offset that.

**What would change the ranking:** askamerica would move first if the 14-counties overcall in expert were weighted above the primary confirmation of 228, or if askamerica had read 228 from the chartbook or tallied it from the county file and marked the private events not checkable. Everyman would pass askamerica only if the "biased" title and the sepsis grade were treated as verdict errors.

## Severity invariant

No flag. Askamerica ranks above everyman.

## Recipe check

- **Already reached:** `fact-check-a-news-article` covers grading from the primary source. `the-unit-of-aggregation-is-a-choice-that-changes-the-answer` covers the choice of unit. Askamerica separated county counts from hospital counts and split the 2010 level from the change.
- **Primary total behind a file too large to fetch:** the chartbook exceeded the fetch limit. Askamerica had the publisher's county file and `geo.rural_urban_continuum` but did not tally the rural subset. A useful addition to `fact-check-a-news-article`: when a report cannot be fetched and the publisher posts its data file, rebuild each total and subgroup total from that file, joining county FIPS to `geo.rural_urban_continuum` (`metro_nonmetro`) for rural splits, and state that the publisher's rural definition may differ.
- **Private events:** the same recipe limits "not checkable here" to opinions and attacks, and excuses only private remarks from grading. It could add: a private individual's medical or family event known only from their own account is graded as an attribution (the outlet reports it), with the event itself marked unverified.
- **Askamerica's own good practice:** opening every in-article hyperlink found three wrong ones. This is worth keeping as a step.

Askamerica is not #1 because expert confirmed the rural figure from the primary report. The warehouse has no county or hospital obstetric-status table.

Proposed resolution: a — the warehouse lacks a county-level hospital obstetric-status table (UMN RHRC, 2010 onward) that would join to `geo.rural_urban_continuum`; askamerica already filed it as a sourcing request.

## Corpus gaps stated

- "AskAmerica has no table of which counties or hospitals offer labor and delivery, so those claims were verified against primary sources outside the warehouse. A data request was filed; new series typically take 24-48 hours." (`agent.md`; the report says the same.) The logged request: "No county-level hospital obstetric-unit status table (RHRC 2010-2024)".

Related limit, a fetch limit and not a warehouse gap: "The state-by-state chartbook exceeds the 25MB fetch limit, and no national rural tally was run from the county file." No claim was graded "not checkable here".
