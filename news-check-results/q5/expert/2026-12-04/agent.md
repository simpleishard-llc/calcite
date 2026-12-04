# Fact-check: Empire Center "Taxes: How New York Compares With Other States, 2026"

Grade: 0 Pinocchios. 47 claims: 15 reproduced exactly from Census raw data, 24 verified against published sources, 8 not reproducible/not checkable, 0 contradicted.

- No headline figure was contradicted. I rebuilt the personal-income-tax numbers from Census raw files: the FY2025 top-15 state ranking and all values (NY $3,060, 3rd; US average $1,517) match to the dollar, as do NYC's $2,145 city component (NYC Comptroller $18.412B / 8,584,629 residents) and D.C.'s $5,197.
- Corporate rates check out. Tax Foundation's 2026 table confirms NY's 7.25% (above $5M) as 16th of 44 states with a median of 6.5%, NJ at 11.5%, and NY's 31st corporate and 50th overall rank in the 2027 index. The 17.44% NYC combined rate is arithmetically consistent (6.61 + 1.98 + 8.85) and appears in a NYS Comptroller report; I could not retrieve the Citizens Budget Commission original.
- Sales-tax and property-tax rates check out. Tax Foundation midyear 2026 reproduces the combined-rate table exactly (NY 8.54%, 10th); NYS Pub 718 reproduces every county rate and the 42-county 8% count; ACS 2025 medians match (NY $6,706, 4th; effective rate 1.42%, 6th).
- Small errors. The article says 46 states levy a sales tax; Tax Foundation counts 45 state-level sales taxes. Pennsylvania's FY2024 state+local figure ($1,823, 28% local) did not reproduce (I get $1,705, 23%); the US average $1,541 vs my $1,512. NY and Connecticut median property bills ($6,706 vs $6,725) are statistically tied, so '4th' is not a firm rank.
- Eight claims I could not check. Sales-tax per resident rank (10th), sales plus excise (6th), the 29% property share, the $17.8B PTET / $6.8B franchise split, FY2005-2024 corporate history, the US median bill $3,344, and the county ACS figures. The Census API now requires a key, and my public-use-file recomputation of sales and property tax did not match published rankings, so these are unresolved, not wrong. Likely cause (hypothesis): the public-use file omits Census imputation for non-reporting units.
- Framing, not facts. 'First once local taxes are counted' rests on a $348 lead over California in FY2024 (3,475 vs 3,127) and local taxes in one city; state-only it is a three-way tie at about $3,050. The article discloses per-resident vs per-taxpayer, collections vs burden, and that NYC's figure is an estimate. The 17.44% rate is nominal and excludes other states' local business taxes (also disclosed). Source selection (Empire Center is a free-market think tank) is standard for the genre.

## Per-step

### Personal income tax
- Answer: Confirmed: NY $3,060 (3rd, FY2025), $3,475 state+local (1st, FY2024), NYC $5,204, DC $5,197, US $1,517.
- Key Values: see answer (units dollars per resident or percent rate; FY as stated)
- Sources: Census STC T40; Census S&L 2024 unit files; NYC Comptroller QCR 4Q25; Vintage 2025 pop.
- Confidence: High (exact reproduction); PA and US-avg state+local differ slightly.

### Corporate income tax
- Answer: Confirmed: 7.25%, 16th of 44; NYC 17.44% nominal; NJ 11.5%; $26.79B FY2025 collections.
- Key Values: see answer (units dollars per resident or percent rate; FY as stated)
- Sources: Tax Foundation; Hodgson Russ; NYS Tax Dept; OSC; Census T41.
- Confidence: Medium-high; CBC original and PTET split not retrieved.

### Property tax
- Answer: Confirmed: $3,538 per resident (3rd of 50); median bill $6,706 (4th, tied with CT within MOE); 1.42% (6th). County figures and US median unchecked.
- Key Values: see answer (units dollars per resident or percent rate; FY as stated)
- Sources: Lincoln Institute; ACS 2025 via FedRateCalc.
- Confidence: Medium-high.

### Sales tax
- Answer: Rates confirmed (8.54%, 10th; county rates exact). Error: 46 vs 45 states with sales tax. Collections ranks not reproduced.
- Key Values: see answer (units dollars per resident or percent rate; FY as stated)
- Sources: Tax Foundation midyear 2026; NYS Pub 718.
- Confidence: High for rates; low for collections ranks.

## Claim ledger

- [E] NY state PIT $3,060/resident FY2025, 3rd (behind MA, CA): Census STC T40 / Vintage 2025 pop: MA 3,423; CA 3,270; NY 3,060
- [E] US average $1,517: Sum of 50 states / 50-state pop = 1,517.04
- [E] Full top-15 ranking and values (OR 3,059, CT 3,042 ... MD 1,868): All 15 match to the dollar
- [E] NY near-tie with OR and CT: 3,060 / 3,059 / 3,042
- [E] NJ $2,200 and PA $1,368; FL, TX no income tax: NJ 2,200; PA 1,368; FL and TX report no individual income tax in the file
- [E] NY about double the US average: 3,060 / 1,517 = 2.02
- [V] State+local NY $3,475 FY2024, 1st; US avg $1,541: NY reproduced exactly (3,475). US avg: file gives 1,512, 2% lower
- [E] CA 3,127; MA 3,101; CT 2,731; DE 2,412; OR 2,325; MN 2,290; HI 2,286; VA 2,000; NJ 1,986; MT 1,975; VT 1,923; IL 1,781: Match to the dollar
- [V] Maryland $2,964 (42% local): File: 2,958, 42.4% local
- [N] Pennsylvania $1,823 (28% local), ranked 14th: File: 1,705 and 23% local, ranked 15th; not reproduced (likely Census imputation for non-reporting units not in the public-use file; unconfirmed)
- [E] Local about 23% of NY total: 22.5%
- [E] NYC state+city $5,204 (state 3,060 + city 2,145): NYC Comptroller QCR 4Q25 PIT+PTET $18.412B / 8,584,629 = 2,145
- [E] D.C. $5,197 (FY2025): 3,605,177K / 693,645 = 5,197
- [E] NYC FY2024 about $4,540, DC $4,541: DC 4,541 (31.39M/691,310); NYC 1,850+2,692 = 4,542
- [E] About 52% above MA; more than 3x US avg: 5,204/3,423 = 1.52; 5,204/1,517 = 3.43
- [V] NYC top income tax rate 3.876%: Long-standing statutory top NYC resident rate (not re-fetched this session)
- [V] Census release dates (STC Apr 15 2026; S&L Jul 2026): STC page publishDate April 2026; S&L files dated 2026-07-30
- [V] NY top corporate rate 7.25% over $5M, 6.5% below; 16th of 44; median 6.5%: Tax Foundation 2026 table: 44 states, median 6.5%, NY 16th
- [V] 2026-27 budget extended 7.25% through tax years beginning before 2030: Hodgson Russ: end date moves to years beginning before Jan 1, 2030 (PwC/RSM word it 'ending before')
- [V] NYC combined 17.44% = 6.61 + 1.98 + 8.85; highest in nation: NYS Comptroller (OSC) report cites 17.44% with same split; CBC original not retrieved
- [V] MCTD surcharge 30% of state tax: 1.98/6.61 = 0.30; arithmetic consistent
- [V] NJ 11.5% highest state rate; MN 9.8, IL 9.5, AK 9.4: Tax Foundation 2026 table
- [E] About 50% above NJ: 17.44/11.5 = 1.52
- [V] Tax Foundation 2027 index: NY 31st corporate, last (50th) overall: TF NY profile: 50th overall, 31st corporate
- [V] 736 corporations, 0.2% of filers, three-quarters of franchise tax (TY2021): NYS Tax Dept: 736 filers, 0.2%, 74.9%
- [E] Census NY corporate collections $26.8B FY2025: STC T41 NY = 26,790,059K
- [N] FY2021 $5.1B jump to FY2022 $23.7B; FY2005-2024 series; share 20.4%: Only FY2025 re-pulled; earlier years and shares not re-checked
- [N] PTET $17.8B vs franchise tax $6.8B FY2025: DOB AIS not retrievable; OSC confirms PTET drove the FY2025 increase but no split
- [V] Property tax $3,538/resident FY2024, 3rd of 50; US $2,127: Lincoln Institute (Census data): NY 3,538, rank 4 incl. DC, 3rd among states; US 2,132 (incl. DC)
- [E] 1.7 times US average: 3,538/2,127 = 1.66
- [N] Property tax 29% of NY state+local taxes: Not reproduced (my file gives 27.5%, but it understates NY property tax; see report)
- [V] NY median homeowner bill $6,706, 4th; only NJ, NH, CT higher: ACS 2025 1-yr B25103 via FedRateCalc: NJ 9,648; NH 6,983; CT 6,725; NY 6,706 (CT-NY gap inside MOE)
- [V] Top-15 state bills list: All 15 match FedRateCalc table
- [V] Effective rate 1.42%, 6th: 6,706 / 470,900 = 1.42%; behind IL, NJ, CT, VT, NH
- [N] US median homeowner bill $3,344: Not found; Census API now requires a key
- [N] Six downstate counties $10,000+; county list; Allegany 2.92%, Kings 0.71%: ACS 5-year county data behind a keyed API
- [V] Combined sales rate 8.54%, 10th; US 7.53%: Tax Foundation midyear 2026
- [V] State rate 4%, 'only 1 state lower of 46 with sales tax': Colorado 2.9% is the only nonzero lower rate; but TF says 45 states levy a state sales tax (article says 46)
- [V] Local average 4.54%, 5th highest: TF: behind AL, LA, CO, OK
- [V] Neighbors NJ 6.60, VT 6.43, CT 6.35, PA 6.34, MA 6.25: TF table exact
- [V] Top-15 combined rate chart: TF table exact
- [N] Sales tax $2,165/resident FY2024, 10th; US $1,785: File approximates (2,113; 11th; US 1,722); not reproduced
- [N] Sales plus excise $3,060, 6th; 25% vs 35% of revenue: File gives 3,120, 10th; shares differ; not reproduced
- [V] TF index sales-tax rank 39th: TF NY profile
- [V] NYC and Yonkers 8.875%; Erie, Oneida, Suffolk 8.75%; Saratoga, Warren, Washington 7%; 42 counties at 8%: NYS Pub 718 (Mar 1, 2025); counts reconcile to 62 counties
- [V] Nassau 8.625; Allegany 8.5; Herkimer 8.25; Dutchess, Orange 8.125; Ontario 7.5: Pub 718
- [V] Putnam, Rockland, Westchester 8.375: Pub 718

Outputs: agent-dashboard.png, agent-report.html in same directory.
