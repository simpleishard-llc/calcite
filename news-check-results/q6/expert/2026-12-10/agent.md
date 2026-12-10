# Fact check: NAHB HVAC in New Construction in 2025

![board](agent-dashboard.png)

Summary: every figure in the NAHB piece reproduces from Census data; rating 0 Pinocchios, with two framing caveats

I recomputed the article's headline numbers from the Census Bureau's 2025 Survey of Construction public-use microdata (single-family starts, weighted, not-reported excluded). All checked values match the article to within rounding: heat pumps 49.1% (article 49%), forced air 47.4% (47%), electricity 57.1% (57%), natural gas 38.1% (38%), propane 3.5% (4%), oil 0.06% (<0.1%), central AC 97.8% (98%), Pacific heat pump share 71.9% (72%, up from 46.8% in 2024). Rating: 0 Pinocchios (Geppetto's Checkmark).


"Heat pumps outnumbered forced air for the first time" is true in the starts data but not statistically solid. The gap is 1.7 points; a design-ignorant standard error is about 1.1 points, so it is under 2 SE. In Census's completions table the order is reversed (forced air 49%, heat pump 48%). The piece says "slightly", which is fair, but a reader could take it as a clear crossover.

The causal explanation for the Pacific jump (California and Washington energy codes) is unverified. I confirmed the shift in the data (Pacific natural gas fell from 36.3% to 9.4% of starts). California's 2022 code set a heat pump baseline for permit applications from 1 Jan 2023, and Washington's code also favours heat pumps, but I could not confirm effective dates or tie the 2025 step change to them. It is plausible, not demonstrated; the piece itself only says "following".

Not checkable here: the 2000 baselines (electricity 26%, natural gas 65%, AC 85.5%). The 2000 starts microdata is not published (the soc99 file holds only 1,394 partial 2000 cases). Completions tables for 2000 give heat pump 23%, forced air 71%, AC 85%, electricity 27%, and gas plus propane 70%, which is consistent but not the same universe or precision.

Base: percentages exclude about 4.4% of starts with heating type not reported. Including them gives heat pump 47.0%, forced air 45.3%; the ordering holds.

Census's own highlights page reports completions (1,005,000 homes), not starts. The article's use of starts is explicit and correct, but the two series differ and should not be mixed.


Claim-by-claim

Claim | Article | Census SOC 2025 starts | Verdict | 

Heat pump or forced air primary | 97% | 96.5% | Supported | 

Heat pump / forced air | 49% / 47% | 49.1% / 47.4% | Supported | 

Heat pump, South Atlantic / East South Central | 81% / 82% | 81.2% / 81.9% | Supported | 

Heat pump, ENC and WNC | 6% | 5.5% / 6.3% | Supported | 

Pacific heat pump 2024 to 2025 | 47% to 72% | 46.8% to 71.9% | Supported | 

Fuel: electricity / gas / propane / oil | 57 / 38 / 4 / <0.1 | 57.1 / 38.1 / 3.5 / 0.06 | Supported | 

Gas by division: MidAtl, WNC, ENC, Mountain | 80 / 73 / 69 / 68 | 80.2 / 73.1 / 69.4 / 67.6 | Supported | 

Central AC nationally | 98% | 97.8% | Supported | 

AC, SAtl/ESC/WSC; New England | 100%; 86% | 99.8, 99.9, 99.8; 85.8 | Supported | 

Forced air 71% (2000) to 47%; electricity 26% to 57%; gas 65% to 38%; AC 85.5% (2000) |  | 2000 starts unavailable; completions 2000 consistent | Partly checkable | 

Pacific shift due to CA and WA energy codes | causal | Shift confirmed; cause not testable here | Unverified inference | 

Method and confidence

Answer: article accurate. Key values: n=13,001 sample cases, about 943,000 weighted single-family starts in 2025; 2024 comparison n=13,714. Sources: below. Confidence: high on the 2025 figures (independent recomputation from official microdata); low on the code-causation and 2000 baseline items. Divisional estimates carry sampling error (ENC and WNC are near a 5.5 to 6.3 rounding boundary). The first fetch of the article was blocked by Cloudflare; its text came through the WebFetch tool as a summary, so wording of quotes was not verified verbatim (the piece contains no attributed quotes in the retrieved summary).

Sources


NAHB Eye on Housing, HVAC in New Construction in 2025: https://eyeonhousing.org/2026/12/hvac-in-new-construction-in-2025/

NAHB, HVAC in New Construction in 2024: https://eyeonhousing.org/2025/09/hvac-in-new-construction-in-2024/

Census SOC microdata: https://www.census.gov/construction/chars/xls/soc25.xlsx, soc24.xlsx, soc99.zip; variable list socmicro_variables.xls

Census completions tables: https://www.census.gov/construction/chars/xls/heatsystem_cust.xls, heatingfuel_cust.xls, aircond_cust.xls

Census highlights: https://www.census.gov/construction/chars/highlights.html

California Energy Commission 2022 single-family summary: https://www.energy.ca.gov/sites/default/files/2022-08/2022_Single-family_Whats_New_Summary_ADA.pdf; Washington WSR 22-17-149: https://lawfilesext.leg.wa.gov/law/wsr/2022/17/22-17-149.htm


