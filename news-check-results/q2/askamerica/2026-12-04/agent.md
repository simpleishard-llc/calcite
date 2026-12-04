# The Climate Central article's claims about 2026 U.S. record highs vs. lows, city extremes and climate attribution are balanced and mostly accurate; 6 claims could not be confirmed.

Article: https://www.climatecentral.org/climate-matters/us-record-highs-lows-2026 (Climate Central, Dec 2, 2026; fetched successfully).

**Rating: 1 Pinocchio.**

Report page: http://127.0.0.1:59404/a/1c19f1173dbdf3fa7fcb3f4eb53c5e18.html (report_id 20261204-121743-the-climate-central-article-s-claims-abo)

## Summary
The numbers hold up where I could test them. The article's headline ratio and the 92% attribution figure match Climate Central's own published spreadsheet. City extremes (Palm Springs 118F, Phoenix 117F, Fairbanks -49F in March, Fayetteville 36 highs plus 3 lows, Laredo 6 highs and 7 lows, Central PA 8 highs and 7 lows) match the spreadsheet, and the temperatures match warehouse GHCN-Daily. The NOAA claim that January-September was the warmest on record for the U.S. checks out. Material problems are framing, not facts.

## What was checked against the warehouse
- weather.ghcnd_daily (through 2026-10-31):
  - Palm Springs max 118.04F.
  - Phoenix AP max 116.96F.
  - Fairbanks Intl AP min -49.0F on Mar 1.
  - NW Arkansas station 102F on Sep 5.
- The warehouse cannot reproduce "daily records". GHCN-Daily is loaded from 2010 only, and a record needs each station's full period of record. So record counts were checked against Climate Central's XLSX (fidelity, not independence) and by arithmetic on the article's own figures.

## Claim grades
- Central: 247 cities set nearly 9 times more record highs than lows (2,272 vs 262). The arithmetic is 8.67x. Mostly true, with a framing issue (below).
- 92% of record highs and 2% of record lows made more likely by climate change. True. XLSX: 2,090 of 2,272 = 92.0%, and 5 of 262 = 1.9%.
- Climate change is "driving much of the imbalance". Mostly true. The index threshold is a 1.5x increase in likelihood. The index is the publisher's own model, and the March heat dome also contributed.
- 25,559 national records, 82% highs (20,886 vs 4,673). True arithmetic: 81.7%, ratio 4.47.
- Palm Springs 118F, Phoenix 117F, Fairbanks, Fayetteville (39 total, 36 highs, 103F on Sep 5-8), Laredo and Central PA. All true.
- NOAA: warmest January-September on record. True. NCEI's own page rendered no text, so I relied on search results and the Climate Central September briefing.
- 2026 "very likely" second-warmest globally. Mostly true. Copernicus (through October) says "most likely", about 80%. NOAA's July outlook favored third or fourth. NOAA's September page rendered no text.
- Unsupported, not reproducible (not false): 47% of highs in March and 4x February, the March 21 count of 901, the 386 records at 100F+ and the 84% share, the 148-of-247 cities, the 56% vs 83% century-versus-decade shares, and the monthly shares (58%, 94%, 93%). Arithmetic is consistent for the ones that can be checked from the article's own numbers (47.2%, 99.2%, 59.9%, 44.3%). The monthly counts come from the SERCC tool, which exposes only an interactive map, and ACIS gave no static decade shares.

## Misleading framing to flag
1. The headline uses the 247-city ratio (8.7x). The article's own nationwide network gives 4.5x (20,886 vs 4,673). Both are disclosed in the text, but the headline picks the larger.
2. "Made more likely" means CSI of 1 or higher, so a day only 1.5x more likely counts. That is not "caused by". The index is Climate Central's proprietary product, so the 92% is the publisher grading its own model.
3. The "56% vs 83% by decade" comparison is partly a mechanical feature of how all-time daily records accumulate, and it cannot be tested here.
4. Laredo's record lows: 3 of its 7 are flagged as "made more likely", which sits oddly with the article's line that pollution makes lows far less likely.
5. March accounts for 47% of record highs (one heat dome). The year-to-date totals are heavily driven by one event.

## Limits
- NOAA NCEI pages returned no readable text. The S3 bucket root returned HTTP 403, though the XLSX itself loaded.
- No independent, non-Climate-Central source reproduces the record counts.
