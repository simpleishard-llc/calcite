# The RedState article's claims about Sean Duffy's Thanksgiving air travel update, delay causes and AAA forecasts are too few to rate; 1 claim could not be confirmed.

(Engine headline, unchanged. Report: http://127.0.0.1:61691/a/9b67aef16597da81468a7d508331eeac.html, saved at /Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q2/askamerica/2026-11-30/report.html, report_id 20261130-062434-the-redstate-article-s-claims-about-sean)

Article: Becca Lower, RedState, 2026-11-28, relaying Sean Duffy's X post.

## Verdict: 2 Pinocchios

The article's own facts (AAA numbers, the ground stop) are accurate. The headline "comforting update" rests on Duffy's own unaudited statistics, repeated without any check. One of them, "record-breaking volume", is contradicted by TSA data. The piece also adds a "climate change" gibe and leaves out how large the Nov 13 ground stop was.

## Claim by claim

| Claim | Verdict | Evidence |
|---|---|---|
| AAA forecast: 81.5M travelers, ~6M by air, ~73M (~90%) by car | True | AAA page read: 81.5M total, nearly 73M by car (almost 90%), nearly 6M by air. AAA calls the total a "near-record", down 0.1%, with air slightly below 2025. |
| FAA ground stop over a communications issue; recovery promised by Sunday evening | Mostly true | Warehouse `transport.faa_atcscc_advisories` shows a NATIONWIDE GROUND STOP on 2026-11-13 and its cancellation the same day. The AP quote (read via RedState's Nov 14 page) has FAA Administrator Bedford promising recovery by end of Sunday. Omitted: it ran over four hours, was called the longest nationwide stop in 25 years, and ABC reports over 18,000 cancellations. "Temporarily" understates that. |
| "Record-breaking volume" (Duffy) | Mostly false | `transport.tsa_checkpoint_daily`, Tue-Fri of Thanksgiving week: 2023 9.14M, 2024 9.35M, 2025 9.38M, 2026 9.31M. 2026 is 0.7% below 2025. AAA says air travel was slightly below 2025. |
| 167,412 flights in four days (Duffy) | Unsupported | No FAA/DOT release or independent copy found. That is about 41,900 flights a day, below the roughly 45,000 daily flights AP cites as typical. Flights and passengers are different measures, so this is not a contradiction. |
| "Average delay stayed at 30 minutes" (Duffy) | Unsupported | The metric is undefined. BTS data for 2026 holiday week are not loaded (table ends 2026-08-31). Benchmark for Thanksgiving 2025 Tue-Fri: flights 15+ minutes late averaged 67 minutes late on arrival. |
| Cause shares 45/35/9/4/2/5 (Duffy) | Unsupported | No FAA release found. They sum to 100%. BTS uses different cause categories, so the warehouse cannot reproduce the split. |
| "Weather drives the majority of delays" (Duffy) | Unsupported | Duffy's own 45% is a plurality, not a majority. |
| "Over 50,000 flights a day" Sunday to Tuesday (Duffy) | Unsupported | No source found. |
| Main cause "wasn't tech or equipment issues" (author, central claim) | Unsupported | Rests only on Duffy's breakdown. It leaves out that flight volume (35%) and runway construction (9%) together outweigh weather's share of controllable causes. |
| "Call it 'climate change'" | Not checkable | A figurative jab. One holiday week of storms is weather, not climate change. |
| "Largest, most complex, safest airspace" (Duffy) | Not checkable | Superlatives with no agreed metric. |

## Materially misleading even where facts check out

- A Cabinet secretary's self-reported record and delay statistics are presented as settled good news with no independent source.
- The weather-versus-equipment framing hides that 35% of delays are volume and that the stop two weeks earlier was an equipment and communications failure.
- The ground stop is called "temporary", with no mention of the 18,000 cancellations.

## Limits

- Duffy's X post was read only through the article.
- No FAA/DOT release for his figures was found in the searches run.
- The search for independent copies of the Thanksgiving data returned only pre-holiday coverage.
- The Pinocchio rating is mine. The report engine gave no score, because most claims are unsupported rather than false.

Sources: AAA forecast page, ABC7 NY ground stop story, RedState Nov 13 and Nov 14 pages (read); warehouse tables `transport.tsa_checkpoint_daily`, `transport.faa_atcscc_advisories`, `transport.airline_ontime`.
