# Judge — news q9, 2026-12-26

**Question/claim:** Fact-check the Lynnwood Times article of Dec 25, 2026 reporting Cliff Mass's view that Northwest snowpack is back to near normal (https://lynnwoodtimes.com/2026/12/25/snowpack/).

Rank: [expert, askamerica, everyman]

All three personas ran fresh today. Fingerprint check: everyman OK, expert OK, askamerica used the product prompt verbatim.
A case-insensitive grep for "askamerica" in the everyman and expert directories finds nothing. No unaided arm cites askamerica.ai.

## Answers in brief

| | everyman | askamerica | expert |
|---|---|---|---|
| Grade | 1 Pinocchio | 1 Pinocchio | 1 Pinocchio |
| Claims graded | 22 | 22 in claims.json (13 subject, 9 fidelity) | 25 |
| Central claim | Holds for Washington; "Northwest" is too broad | Mostly true (Cascades 89%, Oregon Cascades 71%) | True for the date (4-state 90%, Cascades 88%) |
| Data | NRCS stations pooled by state; NRCS basin indices | Warehouse SNOTEL to Dec 23; NRCS report files for Dec 25 | NRCS AWDB API; USBR Hydromet |
| Window | Dec 24 and Dec 26; Nov 24; Dec 2025 | Dec 25; Dec 23; Nov 24; Dec 2025 | Dec 24; daily from Nov 20; Dec 2025; April 1 |
| Cascades, about 90% claim | Washington 97%; whole range only "plausible" | 89% | 88% |
| Rockies, about 100% claim | "Roughly right, a bit generous" (basin range) | 89% Montana east, mostly true | 88%, overstated |
| April 1 1983/1998/2016 | WA 111/100/103 | Cascades 118/98/101 | Cascades 120/101/104 |
| Visual | 2-panel chart | 2-panel board; title cut off ("une...") | board: 6 stat tiles and 6 charts |

askamerica rating check: report.html shows Honesty 89/100 (mostly honest) and Bias +82/100 (very biased), and states "About 1 Pinocchio". agent.md says 1 Pinocchio. The engine refuses a stated rating that differs from its own (ClaimScoring.java), so there is no mismatch.

Other defects in the engine output:
- The generated headline calls the claims "very biased and mostly accurate". The bias score is computed on Mass's quoted words, but the headline reads as a judgment of the article. agent.md discloses this.
- The headline says "2 claims could not be confirmed". The tables show 3 Unsupported items. agent.md discloses this too.

## Verification

I pulled WTEQ and medians from the NRCS AWDB service for all WA, OR, ID and MT SNOTEL stations (sum of values over sum of medians).

| Date | WA | OR | 4-state | Cascades (lon box) | OR Cascades |
|---|---|---|---|---|---|
| Dec 24 2025 | 65.3 | 26.0 | 70.6 | 53.4 | 18.1 |
| Nov 24 2026 | 36.8 | 82.2 | 54.3 | 37.2 | 50.4 |
| Dec 23 2026 | 85.8 | 76.6 | 85.5 | 81.6 | 68.1 |
| Dec 24 2026 | 95.3 | 78.6 | 89.7 | 89.0 | 71.1 |
| Dec 25 2026 | 95.5 | 78.6 | 90.0 | 89.3 | 71.1 |

- **Central claim:** "about 90% in the Cascades" holds. All three verdicts are consistent with this. askamerica's 89% and expert's 88% are both within rounding and station-set differences. Oregon lags, as all three say.
- **askamerica warehouse values:** 85% (4-state, Dec 23) and 81% (Cascades, Dec 23) match my 85.5 and 81.6. No open item needs a live query. Its "Dec 25" column is close to my Dec 24 and Dec 25 values.
- **everyman:** Washington 95 and Oregon 79 on Dec 24, and Oregon 82 on Nov 24, all match. It never pooled the Oregon Cascades or Montana east of the Divide, so two of the article's numbers were tested only loosely.
- **expert:** its state and 4-state figures match.
- **Timestamp:** the article says "as of 10 p.m. December 24". The blog page carries datePublished 2026-12-24T12:29-08:00 and reads "as of 10 PM today". expert alone caught this. The article copies the blog faithfully. The post could have been edited later, so "False" is a little firm; the anomaly is real.
- **CPC attribution:** the article links the ENSO diagnostic discussion. I found no Pacific Northwest jet-stream statement in the current page. All three arms flagged this.
- **Reservoirs:** askamerica graded "filling rapidly" True on Seattle data alone and noted that Tolt is still below average. The claim is about rate, and expert's Yakima data (156k to 240k AF in a month) also shows a rise, so the verdict holds on narrower evidence. Neither askamerica's answer nor its call log mentions Yakima. expert adds that Yakima is at 37% of the year-earlier level, and the blog's comments raise the same point. everyman quoted Seattle's "still below normal" and said it found no Yakima figure.
- **WSDOT screenshots:** expert read the images and graded True. everyman graded the chain part "mostly supported" and the screen contents "not checkable here". askamerica graded the claim Unsupported because it did not read the images. Evidence was possible, and "Unsupported" suggests a fault in the article. Its own reason says the claim is not shown to be an error.
- **Not rechecked by me:** Montana east of the Divide (I pulled statewide Montana only, 94.8; askamerica and expert agree at 88-89), the April 1 values for 1983/1998/2016, and Yakima storage.
- **Stale vintage:** none that changes a verdict. The warehouse's newest date used was Dec 23, and askamerica filled Dec 25 from NRCS files.

## Ranking rationale

1. **expert.** The widest claim coverage. It read the screenshots and model maps, caught the impossible timestamp, measured the Yakima reservoirs, added the share of an April 1 peak (about 32%), and included a CPC seasonal outlook. Its numbers reproduce. Minor point: its grade on the timestamp is firmer than the evidence allows.
2. **askamerica.** It tested both headline percentages directly with pooled figures (Cascades 89%, Montana east 89%), and it traced the CPC citation through two editions of the discussion. It sits below expert because it graded the "10 p.m." claim True and missed the timestamp, marked screenshots it could not read as Unsupported, checked only Seattle's reservoirs, and published a confusing "very biased" headline.
3. **everyman.** Sound grade, careful wording, and a good point that "Northwest" is broader than the data. Its tests of the two headline numbers are weaker: the full Cascades figure was not computed and the Rockies were judged from a spread of basin indices. It also leans on a third-party aggregator for a precipitation figure.

What would change the ranking: everyman would pass askamerica if reservoir context, screenshot calibration and the clarity of the headline counted for more than direct tests of the two numbers. This is the closer of the two gaps. askamerica would approach expert with the timestamp catch, a "not checkable here" on the screenshots, and Yakima context.

## Severity invariant

No flag. askamerica ranks above everyman.

## Recipe check

- **A quoted observation time must precede the publication time.** expert's catch; askamerica graded the claim True. Broaden `fact-check-a-news-article`: find the publication time in page metadata or the site feed, then compare it with any stated observation time. A text-only fetch of the blog shows the date and no time of day, so I cannot confirm askamerica's `web_fetch` could see 12:29.
- **Percent-of-median snowpack.** I found no SNOTEL recipe. Process: `weather.snotel_daily` joined to `weather.snotel_stations`; sum of `wteq_in` over sum of `wteq_median_in`; exclude station-days with a median but no reading; check the newest date and fetch NRCS AWDB for later days; early in the season also report the value against the April 1 median. askamerica did all but the last step unaided.
- **Secondary: collections of reservoirs.** `reservoir-percent-full-and-record-low-need-one-basis` covers multi-place headlines and gives the NRCS AWDB RESC route. It was not served in this run; its triggers cover levels, storage and record lows. Adding "filling rapidly" and "reservoirs rising" would reach this case. `environment.usbr_reservoir_conditions` holds only Lake Mead and Lake Powell.

askamerica is not #1. Part of the gap is expert's shell (reading images). The timestamp check is a process step a recipe can carry.

Proposed resolution: b — add to `fact-check-a-news-article` a step that finds the source's publication time (page metadata or site feed) and compares it with any quoted "as of" time.

## Corpus gaps stated

none. askamerica declared no missing table or coverage gap and graded nothing "not checkable here". Related limits it did state, neither worded as a corpus gap:
- "First three columns: AskAmerica weather.snotel_daily. Last column: NRCS report files, provisional, summed by us."
- "The map and road-report images in Mass's post were not viewed."
- "1983 and 1998 from NRCS files; 2016 from the warehouse." `weather.snotel_daily` returned a `history_floor:caution` diagnostic, so this may be a history-depth limit.
