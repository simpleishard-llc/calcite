# Fact-check: OWID Data Insight "The US and EU have sharply reduced emissions of sulfur dioxide..." (Nov 28, 2026)

## Summary: Accurate. 0 Pinocchios (Geppetto), with minor context caveats.
The headline claim holds: SO2 emissions fell about 94% from peak in both the US and EU27.

## Claims
1. US and EU both cut SO2 about 94% from peak. Answer: TRUE. Key values (OWID/CEDS, all sectors, tonnes): US peak 1973 31.14 Mt -> 2022 2.00 Mt = -93.6%; EU27 peak 1980 35.48 Mt -> 2022 2.09 Mt = -94.1%. Sources: ourworldindata.org/grapher/air-pollution.csv (Hoesly et al. 2024, CEDS); EPA Air Pollutant Emissions Trends (US about -94% 1970-2023, ~1.7 Mt, via Statista; not located in EPA text itself); EEA (-78% by about 2009 to over 90% by 2021 from 1990, via Statista). Confidence: high for US/EU27 direction and size; medium-high on exact figure (modeled, differing peak years).
2. SO2 comes from burning sulfur-bearing fuels such as coal; acidifies rain, damages forests and freshwater; harms breathing. Answer: TRUE (standard, EPA acid rain program). Confidence: high.
3. Reductions came from scrubbers, lower-sulfur coal, less coal. Answer: TRUE/consistent with EPA Acid Rain Program and EEA (low sulphur fuels, abatement). Not decomposed quantitatively. Confidence: medium-high.
4. Globally emissions have fallen. Answer: TRUE but modest: world 141 Mt (1979 peak) -> 73.5 Mt (2022) = -47.9%; 2019 81.4 Mt, 2020 69.6, 2022 73.5 (rebound). Confidence: high.
5. Still rising in India and Indonesia. Answer: TRUE through 2022: India 2.98 Mt (1990) -> 11.28 Mt (2022, series max); Indonesia 0.70 -> 3.82 Mt (2022, max). Data end 2022, so "still rising" is a 4-year-old reading. Confidence: medium-high.
6. Hannah Ritchie wrote an air pollution article with country charts. Answer: chart links exist in page (grapher/air-pollution); article not read in depth. Confidence: medium.
7. Author childhood memory that acid rain was in the news: opinion/anecdote, not checkable.

## Caveats / misleading potential
- Peaks differ (US 1973, EU 1980); "relative to peaks" is correctly worded.
- CEDS is a modeled inventory; EU27 pre-1990 is back-cast. Official inventories give somewhat different percentages.
- Does not mention that much of the global total shifted to Asia, so "acid rain faded" is regional, not global. The piece does state global/India/Indonesia caveat.
- Data end 2022.
Not checkable: author's personal recollection only.

Method: fetched page, downloaded OWID CSV, computed peaks in Python. Territories excluded (US Virgin Islands ignored). Files: agent-dashboard.png, agent-report.html.
