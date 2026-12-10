# Judge — news q1 dailycaller-native-vs-foreign-born-employment-nov, 2026-12-10

**Question/claim:** Daily Caller (2026-12-07): native-born employment rose 167,000 in November while foreign-born employment fell 357,000 (CPS household survey), with Brookings/AEI projecting negative 2026 net migration.

Rank: [askamerica, expert, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompts carry both markers (OK); askamerica used the product's own news prompt verbatim (no fingerprint applies). Grep for "askamerica" in everyman and expert answers: no hits. Neither unaided arm cites askamerica.ai. (The only hit is askamerica's own agent.md.)

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Data used | BLS release and Table A-7 (Nov 2025 vs Nov 2026 only), Brookings | BLS A-7, Nov 6 and Dec 4 releases, FRED series, Brookings; warehouse for context (census.acs1_nativity, census.pep_components_of_change) | BLS A-7 current and archived Oct release, empsit t01, Brookings |
| Vintage | Nov 2026 | Oct and Nov 2026 | Oct and Nov 2026 |
| Overall grade | 2 Pinocchios, tentative | 0 Pinocchios | 1 Pinocchio |
| Claims graded | 9 rows | 7 grouped claims in claims.json (5 BLS claims bundle many figures, 1 Brookings, 1 causal) | 8 rows |
| Central claim verdict | "Not checkable here" (no October column) | True (+167K / -357K, FRED and A-7) | True (132,121k to 132,288k; 32,062k to 31,705k) |
| Framing | Notes YoY native decline, NSA, noise | Flags: noisy one-month swings (Oct foreign-born +809K), January population controls, no official migration measure, slug says "American employment" | Flags: NSA native gain, total household employment -190k NSA / +22k SA, YoY native -976k, population controls |
| Visual | none | dashboard.png and report.html | agent-dashboard.png and agent-report.html |

## Verification

Central claim checked against BLS directly.
- BLS archived Oct 2026 release, Table A-7 (NSA): foreign born 32,062 thousand; native born 132,121 thousand.
- BLS Table A-7 current (Nov 2026): foreign born 31,705; native born 132,288. Nov 2025: 30,802 and 133,264.
- Differences: native +167 thousand; foreign-born -357 thousand; YoY native -976 thousand, foreign +903 thousand. All match the article and the figures in askamerica and expert.
- Brookings December 2026 update: both askamerica and expert quote net migration -890k to -340k for 2026; everyman agrees. I did not re-fetch Brookings.

The central claim is true. This supports askamerica and expert. It does not support everyman's "not checkable here". The October values sit in the archived Nov 6 release, which everyman never fetched. Everyman then gave a provisional 2 Pinocchios without checking the headline figures, and its grade is hedged ("moves toward 1 Pinocchio if correct").

Engine rating versus agent.md for askamerica: report.html states "0 Pinocchios on the numbers, with framing caveats"; agent.md states "Overall rating: 0 Pinocchios". No mismatch. claims.json (final): 7 entries, all verdict "true", two marked central. The Brookings claim now sits under subject_claims with a speaker, as described.

Askamerica's warehouse use: its econ.fred_indicators query for the LNU series came back flagged low_coverage:high, and it used FRED/BLS web pages instead. It then added census.acs1_nativity and census.pep_components_of_change values as context only. Those are labelled as a different period and method. That is calibrated use. Open item for the orchestrator: the ACS figures (50,234,858 and 50,409,320) and PEP sums (1,262,202 for the year ending June 2025) are warehouse numbers I cannot check. They are not load-bearing for any verdict.

Calibration of the grade. All three agree the figures are right. Expert's 1 Pinocchio rests on a concrete finding: total household employment fell 190k NSA (164,183k to 163,993k), which I can partly confirm (the Oct total 164,183k matches the BLS page). Askamerica lists framing issues (noisy swings, population controls, slug) but still grades 0 and calls the piece "balanced and accurate". Its own flags sit awkwardly with a grade of "nothing but facts". It did not make the NSA-versus-total-employment point.

Coverage. Everyman missed the Oct-based labor-force claims by marking them unverifiable. Askamerica added the causal claim (crackdown contributing to slower labor force growth) and the foreign-born population and not-in-labor-force claims; expert did not list the causal claim. Expert did not grade the NILF claim separately.

## Article check (added after coordinator query)

I fetched the article. It states, verbatim: "Compared with November 2025, native-born employment fell by 976,000 while foreign-born employment rose by 903,000," and "Native-born employment rose by 167,000 in November as foreign-born employment fell by 357,000," and "The estimates are unadjusted for seasonal swings." It gives no total employment figure and mentions the payroll survey's -6,000.

So expert's claim that the piece "leaves out that native-born employment is down 976k YoY" is wrong about the article, and its "NSA" point is also disclosed by the piece. Only the omission of total household employment (-190k NSA, +22k SA) stands. Expert's 1 Pinocchio rests mainly on those two incorrect premises. Askamerica's listing of the YoY figure as a claim the piece makes is correct. Everyman hedged ("does appear to include the yearly figure") and was also right on that point.

## Ranking rationale

1. askamerica: correct central verdict, widest claim coverage (including the causal claim), primary sources, and a 0 grade that fits an article that gives the YoY decline and the NSA caveat itself. Its flags (noisy swings, Oct foreign-born +809K, population controls, slug) are fair. It missed the total-employment point and its "balanced and accurate" is a little generous, but it makes no false statement about the article.
2. expert: correct central verdict and numbers, and a good total-employment finding. It misdescribes the article (YoY and NSA were stated), and that error drives its grade. A fact-checker that misreads the piece it checks loses to one that reads it correctly.
3. everyman: could not verify the central claim although the source was reachable, left three claims ungraded, and gave a tentative grade. It read the article's YoY content correctly.

What would change the ranking: if the total-employment omission is judged serious enough alone to justify 1 Pinocchio, expert returns to first. If the orchestrator finds the warehouse context numbers wrong, askamerica's lead narrows only if they were used as evidence, which they were not.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

Recipe fact-check-a-news-article (recipes.json) was served to askamerica and covers the method. Expert did something askamerica did not (its other framing points were wrong about the article): it computed the aggregate (total civilian employment, NSA and SA) behind a subgroup headline. A subgroup gain reads differently when the total fell. Askamerica found the foreign-born series but not the total. A broadened recipe is warranted: when an article reports a subgroup's gain and another's loss, pull the all-groups total (NSA and SA) and the YoY change and grade the headline against them; and let flagged framing problems set the grade rather than sit beside a 0. Warehouse-native method: econ.fred_indicators holds the national household-survey totals if present for this period (the nativity LNU series came back low coverage, so the web fetch of Table A-7 is the fallback); census.acs1_nativity gives the population base.

Cause: the shape of the grade was a judgment gap, not a data gap.

Proposed resolution: b — broaden the fact-check-a-news-article recipe so subgroup headlines are checked against the all-groups total and unresolved framing flags must lower the grade from 0.

## Corpus gaps stated

- "AskAmerica has no table for labor-force data by nativity, so I graded the BLS figures from BLS Table A-7, the Nov. 6 and Dec. 4 releases, FRED series pages and the Brookings report, each fetched directly. The warehouse supplied context only." (The econ.fred_indicators query for the LNU nativity series was flagged low_coverage:high.)
- Census PEP note in claims.json: "Covers history only; the 2026 projection is Brookings' own."
