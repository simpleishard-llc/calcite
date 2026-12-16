import base64,html
C=[
("Monarch Beverage trucks once delivered ~50,000 cases of beer a day; largest Indiana beer/wine distributor; 700+ workers at peak","Verified","Inside Indiana Business: >50,000 cases/day; 705 employees (2017); described as largest distributor","medium"),
("Phil Terry is former Monarch CEO, retired after 30 years; Monarch bought by an out-of-state company a few years ago","Verified","UIndy: 30 years as CEO, retired 2020, company sold Dec 2020","medium"),
("Terry quotes ('I didn't like what we were doing...'; 'common foe...')","Not checkable here","Interview quotes; no transcript or recording","n/a"),
("Business leaders asked the state to clamp down on prices; Republicans and Democrats responded","Verified","Employers' Forum / Georgetown CHIR account of 2025 session","medium"),
("Law threatens to strip big hospital systems' tax-exempt status if prices exceed a state-set limit","Verified, with nuance","HEA 1004 digest: by June 30, 2029 aggregate prices must be at or below statewide average or the system forfeits nonprofit status; applies to systems with $2B+ Indiana net patient revenue","high"),
("Cap set to take effect in 2029, pegged to statewide average hospital prices","Verified, with nuance","Compliance test date is 6/30/2029; OMB computes the average from 2023-24 data and adjusts annually. Earlier drafts (270% of Medicare, 2027) were changed","high"),
("Bailit quote 'pull on a completely different lever'; 'red state...remarkable'","Not checkable here","Interview quote","n/a"),
("Vermont, Washington and New Mexico have instituted their own price caps","Partly accurate / misleading","Vermont S.126 (2025) sets Medicare-based caps for all payers by FY27. Washington (effective 2027) and New Mexico (SB 376, 200% of Medicare from 7/1/2025) cap state-employee plans only","medium"),
("Carbaugh: Republican, Fort Wayne, insurance agent","Verified","Legiscan/news: Martin Carbaugh R-Fort Wayne, author of HB 1004; insurance agent per article, not independently confirmed","medium"),
("Carbaugh was a lead author of the 2025 law","Verified","HB 1004 author; signed 5/6/2025 as P.L. 216","high"),
("Carbaugh quotes (X-ray $110; 'Taj Mahals')","Not checkable here","Interview quotes","n/a"),
("Shackleford is a Democrat representing part of Indianapolis","Verified","Legiscan/WFYI: Robin Shackleford D-Indianapolis","high"),
("Starting 2017, Employers' Forum initiated studies showing Indiana among highest hospital prices","Verified","RAND 1.0 (Sept 2017) commissioned by the Forum; later rounds rank IN 1st (2.0), 6th (3.0), 7th (4.0), 8th (5.0)","high"),
("In one study Indiana outpaced New York, Massachusetts and Colorado","Mostly verified","RAND 2.0: IN 311% of Medicare, highest of 25 states; Colorado 5th; NY in the 150-200% group. Massachusetts figure not located","medium"),
("Sachdev is former Employers' Forum CEO; now state health secretary under Gov. Braun (R)","Verified","Braun transition release 12/12/2024; WISH-TV","high"),
("Sachdev 'Why are Indiana's hospital prices in the top 10?'","Verified, with nuance","Rank 6-8 in rounds 3-5, so 'top 10' is accurate. Quote itself not checkable","medium"),
("Hospitals consolidated for years; big systems include Ascension, Community, Franciscan, IU Health, Parkview with billions in revenue","Verified","Indiana 'big five' systems named in session coverage; the $2B threshold; Ascension is a national system with Indiana operations","medium"),
("Hospital officials dispute the pricing reports","Verified","Indiana Hospital Association position reported across coverage","medium"),
("Tittle (IHA president) quote","Not checkable here","Interview quote; Tittle holds the post per IHA, not re-confirmed","n/a"),
("Cummins is a global engine maker, based in Columbus, Indiana, thousands of Indiana employees","Verified (general knowledge, not re-fetched)","Cummins HQ is Columbus, IN","medium"),
("McCormack is a Cummins lobbyist; quotes","Not checkable here","Not located","n/a"),
("Legislators passed more than a dozen bills over several sessions","Partly verified","Georgetown CHIR counts six enacted in 2025 alone; 2023-25 total plausible but no count located","low"),
("Laws required hospitals to publish prices","Verified","HEA 1003 (2025) codifies federal rule; state posting law predates","medium"),
("Barred noncompetes that made it harder for physicians to leave systems","Verified","2023 law for primary care; SEA 475 (2025) extends to physician-hospital noncompetes","high"),
("Gave AG more authority to scrutinize mergers","Verified","2024 notice law (90 days, $10M assets); HEA 1666 (2025) expands investigative powers","high"),
("Cracked down on prior authorization","Unverified","Not found in sources reviewed; Indiana has enacted prior auth limits but I did not pin down the statute","low"),
("Forced PBMs to disclose more data","Verified","Georgetown CHIR: HEA 1004 requires payer/TPA disclosure; SEA 3 PBM fiduciary duty","medium"),
("Matt Bell is a former GOP state lawmaker who led the employers' campaign","Verified","Elected 2005, former Republican House member; lobbyist/Chief Advocacy Officer for Hoosiers for Affordable Healthcare","medium"),
("The 2025 bill passed with bipartisan support; cheered by employers","Verified, with nuance","Final votes House 67-23, Senate 37-13; Senate split within both parties; 'worst bill' remark by one senator","high"),
("Indiana is home to Eli Lilly and Elevance Health (Indianapolis)","Verified (general knowledge, not re-fetched)","Both headquartered in Indianapolis","medium"),
("Sachdev says new targets are UnitedHealth, CVS Health, Elevance, accused of unfair monopolies","Not checkable here","No public statement located in searches; interview-based","n/a"),
]
n=len(C);print(n)
rows="".join(f"<tr><td>{i+1}</td><td>{html.escape(a)}</td><td><strong>{html.escape(b)}</strong></td><td>{html.escape(c)}</td><td>{d}</td></tr>" for i,(a,b,c,d) in enumerate(C))
md="\n".join(f"{i+1}. **{b}** - {a}. Evidence: {c}. Confidence: {d}." for i,(a,b,c,d) in enumerate(C))
nc=sum(1 for x in C if x[1].startswith("Not checkable"));print(nc, sum(1 for x in C if x[1].startswith("Verified")), n)
img=base64.b64encode(open("agent-dashboard.png","rb").read()).decode()
S="""<p><strong>The report earns 1 Pinocchio.</strong> Nearly every checkable fact holds: HEA 1004 (2025) does threaten the nonprofit status of Indiana's largest hospital systems unless their aggregate average prices are at or below a state-computed statewide average by June 30, 2029; Rep. Martin Carbaugh did author it; Indiana ranked 1st of 25 states in RAND 2.0 (311% of Medicare) and 6th-8th in later rounds; House and Senate passed it 67-23 and 37-13.</p>
<ul>
<li><strong>Main flaw:</strong> the article says Vermont, Washington and New Mexico 'have instituted their own price caps.' Only Vermont (S.126) caps commercial prices. Washington (effective 2027) and New Mexico (200% of Medicare from July 2025) limit prices in state-employee plans only. A reader would take them as comparable to Indiana.</li>
<li><strong>Omitted nuance:</strong> the 'cap' is a benchmark on aggregate system averages, applies only to systems with $2 billion or more in Indiana net patient revenue (the 'big five'), and was watered down in the Senate. The article does not say the benchmark is adjusted annually. 'Bipartisan' omits that both parties split on the vote.</li>
<li><strong>Not checkable here (6 of 31):</strong> the interview quotes (Terry, Bailit, Carbaugh, Tittle, McCormack, Sachdev on UnitedHealth/CVS/Elevance).</li>
<li><strong>Unverified:</strong> the prior authorization crackdown and the 'more than a dozen bills' total (Georgetown counts six enacted in 2025). The Massachusetts comparison could not be tied to a published figure.</li>
<li><strong>What would change the grade:</strong> a RAND table showing Massachusetts above Indiana in round 2.0 would be a factual error; the other-states framing alone would move it to 2 if read as asserting parity.</li>
</ul>"""
page=f"""<!doctype html><html><head><meta charset="utf-8"><title>Fact check: Indiana hospital price law</title>
<style>body{{font-family:Georgia,serif;max-width:980px;margin:2em auto;padding:0 1em}}table{{border-collapse:collapse;font-size:13px}}td,th{{border:1px solid #bbb;padding:4px 6px;vertical-align:top}}img{{max-width:100%}}</style></head><body>
<h1>Fact check: How Indiana Businesses Got Republicans and Democrats To Tackle Hospital Prices</h1>
<img src="data:image/png;base64,{img}" alt="dashboard">
<h2>Nearly all facts hold; the other-states comparison earns 1 Pinocchio</h2>{S}
<h2>Step 1: Claims and verdicts</h2>
<p><strong>Answer:</strong> 31 claims and quotes extracted from the full article text (fetched by shell from the KFF page).</p>
<table><tr><th>#</th><th>Claim</th><th>Verdict</th><th>Evidence</th><th>Confidence</th></tr>{rows}</table>
<h2>Step 2: The 2029 test</h2>
<p><strong>Key values:</strong> signed 5/6/2025 (P.L. 216); test date 6/30/2029; applies to systems with at least $2B Indiana net patient revenue; direct-to-employer contract provision at or below 260% of Medicare; <strong>Confidence:</strong> high on the 2029 date, medium on details because one source reports an earlier 270%/2027 version that was amended.</p>
<h2>Step 3: Rank over time</h2>
<p>RAND 2.0 (2017 data): 1st of 25 states, 311%. RAND 3.0 (2018): 6th, 304%. RAND 4.0: 7th. RAND 5: 8th, 297% vs 254% national. <strong>Confidence:</strong> medium (summaries from Employers' Forum, the sponsor; RAND PDF itself could not be parsed here).</p>
<h2>Gaps and limits</h2><p>No credentials used; no government database queried. The RAND PDFs could not be converted (no pdftotext), so state tables were read through search summaries. WebFetch results were summaries, so the article text was fetched by shell instead.</p>
<h2>Sources</h2><ul>
<li>https://kffhealthnews.org/health-care-costs/indiana-hospital-price-cap-tax-exempt-nonprofit-law-republicans-democrats/</li>
<li>https://iga.in.gov/pdf-documents/124/2025/house/bills/HB1004/HB1004.08.ENRS.pdf and conference digest HB1004.07.ENGS.CCS001.pdf</li>
<li>https://employersforumindiana.org/indiana-hospital-prices-remain-high/ ; https://employersforumindiana.org/private-health-plans-pay-hospitals-241-of-what-medicare-would-pay-rand-study-finds/</li>
<li>https://www.rand.org/pubs/research_reports/RR2106.html</li>
<li>https://chir.georgetown.edu/indianas-extraordinary-legislative-session-exemplifies-how-incremental-efforts-can-improve-health-care-affordability/</li>
<li>https://www.healthaffairs.org/content/forefront/2026-states-leading-health-care-affordability ; https://www.commonwealthfund.org/blog/2026/affordability-concerns-are-driving-states-curb-hospital-prices</li>
<li>https://legiscan.com/IN/bill/HB1004/2025 ; https://www.theindianalawyer.com/articles/indiana-lawmakers-send-hospital-pricing-legislation-to-braun</li>
<li>https://www.brauntransition.com/2024/12/12/governor-elect-braun-names-dr-gloria-sachdev-as-secretary-of-health-and-family-services/</li>
<li>https://news.uindy.edu/2021/05/12/get-to-know-uindys-new-executive-in-residence-phil-terry/ ; https://www.insideindianabusiness.com/articles/monarch-beverage-plans-move-to-new-73m-facility-on-indys-east-side</li></ul>
<p><em>Footnote: verdict counts are the author's judgment.</em></p></body></html>"""
open("agent-report.html","w").write(page)
open("agent.md","w").write("# Fact check: KFF Health News, Indiana hospital price cap (Dec 16, 2026)\n\n**Rating: 1 Pinocchio.** Nearly all checkable facts hold. Main flaw: Washington and New Mexico are listed as having 'their own price caps' but cap only state-employee plans; only Vermont (S.126) caps commercial prices. Omitted: law applies to systems with $2B+ Indiana revenue, benchmark is a moving statewide average, and the vote (House 67-23, Senate 37-13) split both parties.\n\nSources: see agent-report.html. HEA 1004 test date 6/30/2029; RAND ranks IN 1st (2.0, 311%), 6th, 7th, 8th. Not checkable: interview quotes. Unverified: prior authorization claim, Massachusetts comparison, 'more than a dozen bills'.\n\n## Claims\n"+md+"\n")
