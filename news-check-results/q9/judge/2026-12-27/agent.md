# Judge — news q9, 2026-12-27

**Question/claim:** Fact-check of Inside Climate News, "The Federal Government Has the Power to Rescue Animals From Abuse. Why Do Officials Rarely Use It?" (Dec 20, 2026). Central claim: USDA enforcement under the Animal Welfare Act weakened in FY2025, with pre-litigation settlements down from 39 to 1, administrative actions from 19 to 8, and warning letters more than doubled.

Rank: [expert, everyman, askamerica]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
A search for "askamerica" in the everyman and expert answers (and the expert report) found nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio (report summary matches agent.md) | 1 Pinocchio |
| Claims graded | 67 table rows, plus quotes; no total given | 54 (34 in the author's voice) | 72, plus 17 quotes listed |
| Central verdict | Holds | Holds; "no claim was found false" | Holds; penalties down 99% |
| Data used | APHIS FY2025, CRS, DOJ, news | APHIS FY2023-25, CRS, ASPCA, AWI, DOJ, 2 warehouse tables | APHIS FY2021-25 (archived), APHIS inspection records mirror, statutes, audits, Form 990 |
| Window | FY2024 to FY2025 | FY2023 to FY2025 | FY2021/FY2023 to FY2025 |
| Errors called | none fabricated; 3 misleading passages | none false; not materially misleading | 3 wrong, 6 misleading |
| Article text | full page as condensed by the fetch tool | short excerpts only | full text via the site's WordPress API |
| Visual | none | report and dashboard | report and dashboard |

Askamerica engine scores in report.html, author's claims: Honesty 94/100 ("honest"), Bias +9/100 ("no consistent lean"), 34 graded, 14 short. I found no separate engine-computed Pinocchio grade; the "One Pinocchio" sits in the report summary and matches agent.md. The report headline says 9 claims unconfirmed while claims.json has 11 `unsupported`; agent.md explains that the other two are statements attributed to Rollins.

## Verification

**Central claim, checked against the APHIS enforcement summaries page (live):**
- FY2025 Animal Welfare Act: "issued 275 official warnings, obtained 8 administrative orders resulting in the assessment of $5,500 in civil penalties", and "suspended or revoked 3 licenses".
- The page gives no Animal Care settlement count. Agency-wide it shows 487. The itemised programs are 468 + 6 + 12 = 486. The "1" is therefore a remainder. Expert and askamerica both say this. Everyman marks 39 to 1 "Confirmed" while noting the page gives no total, which is weaker support.
- FY2024, checked against CRS IF13002 (May 19, 2025): 134 official warnings, 39 pre-litigation settlements ($461,675), 19 administrative orders ($606,583), 16 licenses suspended or revoked; inspectors and supervisors 130, then 115 in March 2025. All match the arms.
- This supports all three central verdicts.

**Article text.** I fetched it through the site's public WordPress API. It does say "$12,000", "red ruffed lemurs", "four kangaroos —several likely caused by ingesting rat poison", "15,000 to 35,000 non-human primates are imported annually for research, zoos and use as pets", and "Two more months passed before the Justice Department secured the animals' surrender".

**Chinchilla omission.** The DOJ release confirms a complaint in August 2026, a restraining order on Aug 21, and about 800 animals surrendered before the consent decree. Everyman and expert both caught this. Askamerica fetched the same release and missed it.

**Mystic penalty.** Search results (NBC Connecticut, Insurance Journal) give $12,200. Expert calls "$12,000" wrong, askamerica "mostly true", everyman "not checkable". "Wrong" is strict for a $200 difference; "mostly true" is the fairer grade. Everyman missed a figure that was easy to find.

**Other differences:**
- Pet imports: expert grades the sentence wrong because primates may not be imported as pets (42 CFR 71.53). Everyman calls "for pets" doubtful. Askamerica did not grade it.
- Lemur species (red against black-and-white) and the rat poison count (two, not several): only expert. I did not open the inspection reports to check these.
- Get-tough pledge dated after FY2025 ended: everyman and expert. Askamerica missed it and graded "in 2025 ... plummeted" true with no note on sequence.
- Jarkesy timing (fiscal 2025 began before Trump took office; AWI counts 63 fines before and 5 after): all three caught it. Askamerica and expert cite the AWI study; everyman used a secondary account of it.
- Base year: askamerica (warnings 214 to 275 and settlements 15 to 1 against FY2023) and expert ($258,450 in FY2023) both give it. Everyman does not.
- Winders' "more than 40 percent" is a share of all warned facilities: askamerica and expert caught it. Everyman left it unverified.

**Calibration faults in askamerica:**
- "22 trial and supervisory attorneys" is graded true. Its own evidence is a job posting saying "approximately 20 attorneys". The figure is a spokesperson's statement to the outlet; the other arms say not checkable.
- The 1960s textbook claim is graded true on one scholar's interview.
- `misleading_framing` was set to false although two material omissions or sequence problems were available from pages it fetched.
- Large parts of the piece were not checked: the Havok timeline, the Michigan zoo, the kangaroos and sheep, Sloth World, the science claims, tens of millions of animals, primate imports. Its "not checked" list names the Havok timeline, the Michigan lemur and the 10 deaths; the other items fall only under a general line about sentences not returned in the excerpts.
- To pass the report tool's headline check, the arm added the search-listing title to the article text it submitted. It disclosed this.

**Run faults in askamerica (from calls.jsonl):** one `semantic_search` timed out after 212 s; one query had a connection reset; one `fiscal.exempt_org_990` query errored before succeeding.

## Ranking rationale

**1. expert.** It read the whole article and graded the most claims against the deepest primary evidence. It used inspection records to settle claims the others left open (Half Moon's 117 citations, the lemur, the chinchilla inspections). It found the framing problems, the Jarkesy timing and the base year. Weak points: "false or wrong" for $12,200 is harsh, and some record-level calls rest on a third-party mirror.

**2. everyman.** It covered nearly the whole piece, with honest labels for what it could not reach. It found two context problems askamerica missed: the chinchilla omission and the pledge sequence. It also raised the Jarkesy timing, as askamerica did. Weak points: no FY2023 baseline, many entries rest on search summaries, the Mystic figure was missed, and there is no visual.

**3. askamerica.** The central verdict is right, and it is closer to second than the grade line suggests. It has the FY2023 baseline, the Winders denominator, the $12,200 figure, the limited scope of the 1990 provision, the Jarkesy timing and stronger sourcing than everyman. It loses on coverage: it worked from excerpts, skipped whole sections, missed both the omission and the sequence problem, concluded the piece is not materially misleading, and marked two weakly supported claims true.

**What would change the ranking.** Askamerica would pass everyman if it had read the full article and reported the chinchilla August suit. If coverage were set aside and only the headline numbers and sourcing counted, askamerica would sit above everyman.

## Severity invariant

SEVERITY DEFECT: askamerica at or below everyman

Cause: the arm graded from excerpts. It tried the article URL, an /amp/ variant and several aggregator copies, but the connector log shows no Wayback attempt for the article, although the served fact-check recipe tells it to. Without the full text it missed whole sections. Separately, it did not compare the DOJ release it fetched with the article's chinchilla narrative.

## Recipe check

Worth teaching:
- Expert got the full text from the publisher's WordPress endpoint (`/wp-json/wp/v2/posts?slug=<slug>`) when the page was blocked to scripts.
- Everyman and expert read each case narrative against the agency release to find what the article leaves out, and dated each "vowed" or "announced" item against the period of the data.
- Expert checked case claims against per-facility inspection records rather than stopping at summary counts.

Existing recipes: `fact-check-a-news-article` (step 1 covers Wayback on 403), `known-official-source-403-try-wayback-before-giving-up`, `retry-a-working-access-technique-before-declaring-a-source-unreachable`.

Proposed broadening of `fact-check-a-news-article` (process only):
1. A partial or excerpt-only article is treated like a 403. Before grading, web_fetch the Wayback snapshot and, for WordPress sites, `/wp-json/wp/v2/posts?slug=<slug>`. Do not submit a report on excerpts until both have been tried.
2. For each case the article narrates, web_fetch the primary release it rests on and list events in that release that the article omits (earlier filings, orders, surrenders). Record material ones in `misleading_framing`.
3. For each "vowed X, yet Y" construction, date both and check the order against the fiscal year of the data.
4. A figure that a spokesperson or interviewee gave the outlet is not `true` on a merely similar number.

There is no warehouse table for Animal Welfare Act enforcement or inspections, so there is no schema/table method for the enforcement claims. `law.usc_sections` and `fiscal.exempt_org_990` covered what they could.

Secondary sourcing candidate (not the resolution, since everyman ranked higher without it): APHIS inspection reports, which expert read through the Data Liberation Project mirror. They bear on several claims askamerica left `unsupported`, including Half Moon's citations and 84 animals, the 363 chinchillas and the Lovelace beagles.

The cause is (c). The Wayback step already existed in the served recipe and was skipped, so the guard belongs where the article is fetched and where the report is submitted: when the article fetch is blocked, `web_fetch` should name the next fetch routes, and `preview_report` should refuse excerpt-only article text unless those routes were tried. Open item: check whether McpServer.java already does either, and whether the connector's `web_fetch` can reach the WordPress endpoint.

Proposed resolution: c — guard article retrieval at the point of use (blocked fetch names the Wayback and WordPress routes; preview_report refuses excerpt-only text until they are tried).

## Corpus gaps stated

- "AskAmerica holds no USDA enforcement or inspection table. The warehouse was used for the statute (`law.usc_sections`) and the aquarium's revenue (`fiscal.exempt_org_990`); everything else is agency, court and published sources."
- report.html, central claim: "APHIS summaries and OIG audits bear it out. No warehouse table holds AWA enforcement."
- report.html, several claims: "Warehouse searched for APHIS animal welfare inspection" / "USDA Animal Welfare Act warnings and penalties United States", with no table found.
- report.html, attorney headcount: "Warehouse searched for Justice Department attorney staffing Wildlife and Marine Resources Section headcount", with no table found.

No askamerica number needs a live warehouse query to settle the ranking. The aquarium revenue ($31,819,627) matches the figure expert took from Form 990.
