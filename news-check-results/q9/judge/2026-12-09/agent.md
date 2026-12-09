# Judge — news story q9, Inside Climate News "El Niño weather extremes", 2026-12-09

**Question/claim:** Fact-check the Inside Climate News piece (published 2026-12-03, https://insideclimatenews.org/news/03122026/el-nino-weather-extremes/): WMO outlook for a record El Niño, November 2026 at 2.05C above preindustrial, impacts and quotes. Grade on the 0-4 Pinocchio scale.

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman and expert prompt.md carry both fingerprint markers (composed by compose_prompt.py); askamerica used the product's own news prompt verbatim. A grep for "askamerica" in the everyman and expert answers found no match, so no unaided arm cites askamerica.ai.

Context: the publisher returned HTTP 403 to askamerica's engine fetch and to the /amp/ copy. askamerica was resumed once because its first report entered only 3 graded claims and carried no rating ("too few to rate"). It was asked to enter the claims its answer already discussed. In doing so it also fetched sources for three of them (Copernicus, Indonesia fires, WFP) that its first pass had left ungraded. Those three grades came after a resume prompt that named them. calls.jsonl holds three sessions (seq restarts at 1 three times); the last one is the resume.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Article text | WebFetch gave only a summary; quotes not matched word for word | Not read (403); worked from the WMO release and AFP copies | Claims carry article-specific wording (Hausfather email, "last week", "100%"), so the text was apparently read; the answer does not say how |
| Data used | Web search results, not page reads, for WMO, Copernicus, WFP | WMO release read directly; warehouse ENSO tables (ONI, RONI, Nino 3.4 monthly); Watchers/ERA5, WFP, Straits Times read directly | WMO release and factsheet, Watchers (ERA5), WFP, SOFI 2026, Carbon Brief, UNRIC |
| Vintage | Nov 2026 / WMO 3 Dec | Nino 3.4 through Nov 2026; WMO 3 Dec | WMO 3 Dec; Copernicus prelim |
| Overall Pinocchio grade | 1 | 0 | 1 |
| Claims graded | 9 rows (about 6 with a verdict; 1 not checked in detail, 3 not checkable) | 10 (all graded true or mostly true, none marked unsupported) | 20 (14 verified, 3 imprecise, 3 not checkable) |
| Central claim verdict | "Mostly accurate"; core numbers check out | "Mostly true" for strongest since 1950; holds on ONI and Nino 3.4, not on CPC's RONI | "Verified" (WMO); no claim false |
| Visual | none | 6-panel dashboard (Nino 3.4 months, ONI vs RONI, others) | small board (agent-dashboard.png) |

## Verification

Central claim checked myself against the WMO release (wmo.int/media/news/record-breaking-el-nino-set-continue-until-least-march-2027):
- "a near-100 % certainty of El Niño conditions persisting through March 2027"; 90% for Feb-Apr and 80% for Mar-May 2027.
- "a record 3.6 °C above normal during December 2026–February 2027".
- Saulo: "we are running out of superlatives for this event"; "the strongest El Niño since the start of modern datasets in 1950".
- Guterres: "turning an already overheated world into a planetary pressure cooker".
- The WMO page does not mention Copernicus or a 2C threshold. The 2.05C figure rests on press reports of ERA5 (Watchers, AFP). All three arms call it preliminary.

The WMO release supports all three verdicts on the central claim (the record El Niño is real and WMO says so). It supports expert and everyman on the one wording point: WMO says "near-100%", and the article's "100%" rounds it up. That is a small imprecision.

- Number matches across arms: 2.05C, prior record 1.78C (Dec 2023), 49 million (WFP, Aug 2026), 80% Mar-May, Saulo and Guterres quotes. All agree. No fabricated numbers found.
- everyman flags "since 1900" as unsupported (ERA5 starts 1940). Expert's version is more exact: the baseline is 1850-1900 and the figure is a monthly mean, not a daily average. Both are supported by the WMO and ERA5 facts; neither is contradicted.
- askamerica's warehouse numbers (ONI SON 2026 2.73 vs 2.59; Nino 3.4 Oct 3.25 vs 2.72; RONI SON 2026 2.15 vs 2.40, 2.28, 2.25) are consistent with its logged queries in calls.jsonl, but I cannot query the warehouse. Open item for the orchestrator: confirm the RONI values live.
- Mismatch check: the engine's overall rating in report.html is "0 Pinocchios", and agent.md states 0. No mismatch.
- askamerica's 0 rating was computed over 10 claims that it chose, from an article it did not read. It missed the "100%" rounding, Hausfather, COP31, the FAO hunger figure and the disaster-declaration claim, which the other arms listed. A 0 on an unread article is overconfident, even though the agent states the access caveat clearly.
- Over-grading: everyman graded "Paris goal" and "WFP" on search snippets only; it says so. askamerica graded "peak Dec/Jan" and the quotes true on the WMO text, which exists. Expert graded "COP31 failed" verified from Carbon Brief and UNRIC, which is evidence-backed. No arm graded a claim where no evidence was possible, except that askamerica's "WFP 49M" and "Indonesia 2.9M ha" rest on one source each (it says so).
- Missed claims: askamerica missed 10 claims expert caught. everyman missed expert's COP31, FAO 645M, "never issued 100%" and October-update claims. Expert missed nothing the others caught except askamerica's RONI nuance and Indonesia fire area (expert did not list Indonesia, drought or California flooding impacts).
- Stale vintage: none found. All sources are Nov-Dec 2026.

## Ranking rationale

1. expert. Widest coverage (20 claims), found the real imprecisions ("100%" vs near-100%, "into May", 1900 baseline, monthly vs daily), uses "not checkable" for the private email and unsourced counts, and states medium confidence because the Copernicus bulletin was not retrieved. Its grade of 1 is the best-calibrated.
2. askamerica. Primary-source reads (WMO, WFP, AFP), a warehouse-backed check with a genuinely useful framing flag (the record holds on ONI and Nino 3.4 but not on RONI so far), and an honest access caveat. It loses to expert on coverage (10 vs 20 claims), on missing the "100%" imprecision, and on grading 0 without reading the article. Three of its grades came after a resume prompt that named them.
3. everyman. Summary-only article read, snippet-level evidence, 9 rows with 3 "not checkable" and one "not checked in detail". Its grade of 1 is reasonable and it spotted the "100%" rounding, but evidence is secondary throughout.

What would change the ranking: if the expert did not actually read the article, its claim table would be unsupported and askamerica would move to first on evidence quality. A live query showing RONI values different from those logged would drop askamerica below everyman on the framing flag.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- Existing recipe: `fact-check-a-news-article` already covers a 403: web_search the headline for a syndicated copy, then grade every attributed quote against the primary release. askamerica's last session did fetch the WMO release and grade the quotes. I did not infer which recipe it was served from procedure_served.
- Pattern the others reached that askamerica did not: a full article text (expert's claim list carries article wording), which yields the "100%" rounding and the claims on COP31, FAO hunger and disaster declarations. calls.jsonl shows no fetch of a syndicated copy of the ICN piece (only phys.org and freshfruitportal, which are AFP summaries). Web searches are not logged in calls.jsonl, so I cannot say if it searched.
- Also, the engine let a rating of 0 stand when the article text was never read. A rating cap or an "unread article" note on the rating would be a guardrail, but the note was already in the title.
- Warehouse-native method for the part askamerica did well: `weather.enso_oni_seasonal`, `weather.enso_roni_seasonal`, `weather.enso_nino_monthly`. A recipe line telling askamerica to test "strongest on record" on both ONI and RONI is warranted if not present; no existing recipe id for ENSO was found by grep ("enso", "el ni" return no hits in recipes.json).

Cause classification for askamerica not #1: (b) reachable pattern not used (find a syndicated full copy of the article and enter all of its claims in the first pass).

Proposed resolution: b — in `fact-check-a-news-article`, require a syndicated or archived full-text copy of an unreadable article and a claim list covering all of its quotes and figures before the first rating, and add an ONI-versus-RONI check to the ENSO records pattern.

## Corpus gaps stated

- "no warehouse table" for Indonesia fires (claims.json: "Estimate from one monitor; no warehouse table (Indonesia unmatched in catalog)").
- "No warehouse measure covers a quote" (Saulo and Guterres quotes, claims.json reason).
- Access caveat in agent.md: "insideclimatenews.org returned HTTP 403 on the page and on /amp/. I did not read the article's own wording."
- No claim was graded "not checkable here" or "unsupported" by askamerica.
- Regional impacts (drought in South America, flooding California to Peru, disaster declarations) were searched in the catalog ("El Nino drought flood regional impacts") and not entered as claims; no stated reason.

## Orchestrator follow-up (live check)

`weather.enso_roni_seasonal`: SON 2026 = 2.15 C; the record peaks are DJF 1983 2.40, NDJ 1997 2.28, NDJ 2015 2.25. askamerica's RONI comparison is correct. expert's answer does not state how it read the article; like everyman, it ran with the client's summarizing fetch tool, which can return a summary of a page the engine's own fetch gets 403 on. The ranking is left as judged. One resolution was attempted for this item (recipe `fact-check-a-news-article`, step 1: grade attributed quotes from their primary source when the article is unreadable); the rerun graded the Saulo and Guterres quotes from the WMO release, so the targeted behaviour changed, but the rank did not.
