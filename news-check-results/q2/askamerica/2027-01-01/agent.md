# The FOX 9 article's claims about the Twin Cities' record-warm 2026, drought and late first snow are mostly accurate.

**Correction, January 1, 2027:** This page graded "worsening drought" for summer and "much of the rest of the year" true. The drought had largely ended by early November. Our count from the U.S. Drought Monitor has about 79% of Minnesota in drought on September 1, 7.5% by November 10 and 6.1% on December 29. That wording is misleading, not true. The rating is unchanged.

**Rating: 1 Pinocchio.** No materially misleading framing.

Article: https://www.fox9.com/news/minnesota-weather-twin-cities-experienced-warmest-year-record-2026
Local report page (this machine only): http://127.0.0.1:53675/a/f4bc84fa35facb266c97d6f2f7630a60.html

The headline holds. In preliminary station data (ThreadEx MSPthr, warehouse table weather.threadex_daily), 2026 averaged 51.24 F through Dec 30, ahead of 2024 (50.92), 1931 (50.88) and 2012 (50.85). Dec 31 would need a mean of about -65 F to change that.

## What is wrong
1. "A measurable snowfall record that stood for more than 100 years": **partially false.** The old record was Dec 3, 1928, so it had stood 98 years (station data and [Minnesota DNR](https://www.dnr.state.mn.us/climate/journal/late-first-snows-2026.html)).
2. "Temperatures close to 80 degrees a couple of times" in late March: **partially false.** Only Mar 21 (79 F) was close; the next highest were 73, 72 and 70.
3. "Snowflakes from falling until December for the first time in decades": **mostly true, but understated.** Counting traces, it had never happened in records back to 1884; the previous latest was Nov 21, 1953. "Decades" fits only measurable snow.

## Claims that check out
| Claim | Finding |
|---|---|
| Warmest year in more than 150 years | 51.24 F, record from 1872 |
| Surpasses 2024 and 1931 | Yes (tied at 50.9 when rounded); 2012 is just behind |
| 11 of 12 months warmer than normal | Yes, only January below (1991-2020 normals) |
| 99 days at or above 80 F | 99 |
| 90-degree heat into October | Oct 10 and 11 |
| January below average | 13.7 F against 16.2 |
| -21 F in late January | Jan 23 |
| First -20 F since 2019 | Yes |
| One of the most significant Arctic outbreaks in recent years | DNR: one of the sharpest cold snaps in several years, not historic |
| Couple of record highs in the 50s in February | Feb 14 set one (54), Feb 13 tied one (51) |
| Mid-March snowstorm around St. Patrick's Day | 8.9 in at MSP, Mar 14-15 |
| St. Patrick's Day among coldest in a couple of decades | Coldest Mar 17 since at least 2000 (mean 10.5 F) |
| 81 F dew point on July 27 | Confirmed by the DNR |
| One of the most humid days in Twin Cities history | Confirmed by the DNR |
| Prolonged heat, worsening drought, wildfire smoke | Yes; drought eased from November |
| Much of the growing season well below average rain | Apr-Sep 16.8 in against 22.8; May-Aug 9.6 against 16.9 |
| One of the driest Augusts for much of the state | MSP 4th driest of 156; statewide 14th driest of 132 |
| Fall warmth more exceptional against average | Oct and Nov each +8.3 F |
| Warmest autumn on record | 56.0 F; next 2024 at 55.5 |
| Oct 10-11 the latest 90s on record | Yes (Oct 10 ties 1928's date) |
| Warmth delayed first snow to Dec 12 | First trace or measurable snow on Dec 12; DNR says warmth contributed |
| Broke a measurable snowfall record | Yes, by nine days |
| Winter-like conditions returned around Christmas | 5.7 in of snow Dec 23, 2.1 in Dec 24; high 16 F on Dec 24 |
| December third warmest | 31.9 F through Dec 30, behind 2023 and 1877 |
| El Nino plus long-term warming likely contributed | DNR says probably; exact shares need more study |
| 7 of the 10 warmest years since 2000 | Yes |
| Record replaced was tied two years ago | Yes, 2024 with 1931 |

## Limits
- All 2026 values are preliminary; Dec 31 was not loaded.
- The two FOX 9 monthly chart images were not readable and were not checked.
- Editorial judgments ("most remarkable", "far more impactful", "ironically") were not graded. The article has no attributed quotes.
- No DNR page read here states the annual ranking; it rests on the station computation and [MPR News](https://www.mprnews.org/story/2026/12/31/minnesotas-wild-weather-year-the-five-biggest-weather-events-of-2026).

## Sources
- weather.threadex_daily, weather.climate_normals_daily_1991_2020, weather.climate_area_monthly, weather.drought_monitor_weekly, weather.enso_roni_seasonal
- [DNR late first snows](https://www.dnr.state.mn.us/climate/journal/late-first-snows-2026.html)
- [DNR dew points](https://www.dnr.state.mn.us/climate/journal/80-degree-dew-point-temperatures-twin-cities.html)
- [DNR drought](https://www.dnr.state.mn.us/climate/journal/drought-2026.html)
- [DNR El Nino](https://www.dnr.state.mn.us/climate/journal/el-nino-2026.html)
- [DNR top events candidates](https://www.dnr.state.mn.us/climate/journal/2026-top-5-candidates.html)
- [MPR News year in review](https://www.mprnews.org/story/2026/12/31/minnesotas-wild-weather-year-the-five-biggest-weather-events-of-2026)
- [MPR News Dec 28](https://www.mprnews.org/story/2026/12/28/ending-2026-on-a-warm-note-another-mild-stretch-ahead-into-the-new-year)
