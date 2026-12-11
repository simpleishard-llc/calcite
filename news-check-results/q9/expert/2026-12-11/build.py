import base64, matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
D="/Volumes/main/Users/kennethstott/IdeaProjects/calcite/news-check-results/q9/expert/2026-12-11/"
fig=plt.figure(figsize=(14,9))
fig.suptitle("Epoch Times jobless-claims story (Dec 10, 2026): 0 of 4 Pinocchios",fontsize=16,weight="bold")
tiles=[("193,000","Initial claims wk end Dec 5 (SA)\nDOL: matches"),("181,000","Prior wk (SA), lowest since 1969\nDOL: matches"),("1.661M","Continuing claims wk end Nov 28\nDOL: matches"),("-6,000","Nov payrolls (BLS)\nmatches"),("4.0%","Unemployment rate\nmatches"),("3.7% / -0.1%","CPI 12-mo / month\nmatches")]
for i,(v,c) in enumerate(tiles):
    ax=fig.add_axes([0.03+i*0.16,0.80,0.15,0.11]);ax.axis("off")
    ax.add_patch(plt.Rectangle((0,0),1,1,fc="#eef3f8",ec="#456"));ax.text(.5,.62,v,ha="center",fontsize=15,weight="bold");ax.text(.5,.15,c,ha="center",fontsize=8)
ax=fig.add_axes([0.06,0.40,0.4,0.3])
w=["Nov 21","Nov 28","Dec 5"];v=[191,181,193]
ax.bar(w,v,color=["#89a","#2a6","#c63"]);ax.set_ylim(0,260)
for x,y in zip(w,v):ax.text(x,y+4,str(y)+"k",ha="center")
ax.set_ylabel("SA initial claims (thousands)");ax.set_title("Initial claims, same 0-260k axis")
ax=fig.add_axes([0.56,0.40,0.4,0.3])
lab=["Claims Dec 5\n(Epoch/DOL)","Claims wk Nov 28\n(Epoch/DOL)","Prior-yr wk\nDec 6 2025"];vals=[193,181,235]
ax.bar(lab,vals,color=["#c63","#2a6","#999"]);ax.set_ylim(0,260);ax.set_title("Context: year-ago claims (same axis)")
for i,y in enumerate(vals):ax.text(i,y+4,str(y)+"k",ha="center")
fig.text(0.06,0.33,"Caption left: claims rose 12k from a 57-year low, as reported; 4-wk avg actually fell to 191,750.",fontsize=9)
fig.text(0.56,0.33,"Caption right: claims remain far below the year-ago 235k (DOL prior-year column).",fontsize=9)
rows=["Claims 193k/+12k/181k prior: VERIFIED","Continuing 1.66M vs 1.71M revised: VERIFIED","Payrolls -6k, UR 4.0%: VERIFIED","CPI -0.1% m/m, 3.7% y/y: VERIFIED","Real hourly -0.7% y/y, weekly -0.4%: VERIFIED","Fed 25bp hike Dec 9: VERIFIED (1 source)","'Second hike since Sept': UNVERIFIED","Consensus 191k, GDPNow 1.5%/3.7%: NOT CHECKED","Osmond, Roach, Warsh quotes: NOT CHECKED"]
fig.text(0.06,0.26,"Claim ledger\n"+"\n".join(rows),fontsize=9,va="top",family="monospace")
fig.text(0.5,0.02,"Sources: DOL weekly claims release 2026-12-10; BLS Employment Situation, CPI, Real Earnings (Nov 2026); Central Banking; Fox Business. Pinocchio scale 0-4.",ha="center",fontsize=8)
fig.savefig(D+"agent-dashboard.png",dpi=110)
b=base64.b64encode(open(D+"agent-dashboard.png","rb").read()).decode()
claims=[("Initial claims rose 12,000 to 193,000 (week ending Dec 5)","Verified","DOL release: 193,000, +12,000 from 181,000"),
("Prior week 181,000 lowest since 1969","Verified","Value unrevised per DOL; AP/others report lowest since May 1969; one economist flagged Thanksgiving seasonal noise"),
("Consensus 191,000","Not checkable here","No public consensus source accessed"),
("Claims between 181k and 230k all year","Not checkable here","Would need full-year series; not pulled"),
("Continuing claims 1.66M from revised 1.71M","Verified","1,661,000 vs 1,712,000 (revised from 1,730,000)"),
("Nov payrolls -6,000 vs +90,000 expected","Verified (actual); expectation roughly","BLS -6,000; LSEG forecast ~86,000 per Fox Business"),
("Unemployment 4.0%, first at that level since Jan 2025","Actual verified; 'first since' not checked","BLS 4.0%"),
("Fed raised rates a quarter point, second hike since September","Hike verified; 'second since September' unverified","Central Banking: 25bp, unanimous, Dec 9"),
("Warsh 'pretty comfortable' with labor market","Not checkable here","Transcript not reached"),
("CPI -0.1% in Nov; 3.7% annual","Verified","BLS CPI release"),
("Real hourly earnings +0.3% m/m, -0.7% y/y; weekly +0.3%, -0.4%","Verified","BLS Real Earnings, Dec 10 2026"),
("GDPNow Q4 1.5%, from high of 3.7%","Not checkable here","Atlanta Fed page not readable"),
("Osmond and Roach quotes","Not checkable here","Attributed commentary; no primary text")]
tr="".join(f"<tr><td>{a}</td><td><strong>{b_}</strong></td><td>{c}</td></tr>" for a,b_,c in claims)
html=f"""<html><head><meta charset=utf-8><title>Fact check</title></head><body style="font-family:sans-serif;max-width:960px;margin:auto">
<img src="data:image/png;base64,{b}" style="width:100%">
<h2>Accurate on every checkable number: 0 Pinocchios</h2>
<p>Every figure I could check against the Labor Department and BLS matches: initial claims of 193,000 (+12,000), prior week 181,000, continuing claims 1,661,000, payrolls -6,000, unemployment 4.0%, CPI -0.1% (3.7% year over year), real hourly earnings -0.7% over 12 months. Rating: <strong>0 Pinocchios (Geppetto checkmark)</strong>.</p>
<ul><li><strong>Not checked:</strong> the 191,000 consensus, the GDPNow figures, the Warsh quote, the two analyst quotes, and 'second hike since September'.</li>
<li><strong>Context omitted:</strong> the 4-week average fell to 191,750; claims are well below the year-ago 235,000; the 4.0% unemployment rate partly reflects a shrinking labor force (IBTimes); private payrolls rose 6,000 while government fell 12,000.</li>
<li><strong>Misleading?</strong> The 181,000 low was flagged by an economist as possibly Thanksgiving seasonal noise, so 'modest rise' is fair, not alarming.</li>
<li><strong>Would change the rating:</strong> a wrong Warsh quote or a first-hike date that contradicts the Fed record.</li></ul>
<h2>Claim ledger</h2><table border=1 cellpadding=4 style="border-collapse:collapse"><tr><th>Claim</th><th>Verdict</th><th>Evidence</th></tr>{tr}</table>
<h2>Step: verification</h2><p><strong>Answer:</strong> accurate. <strong>Key values:</strong> as above, weeks ending Nov 21 to Dec 5 2026. <strong>Confidence:</strong> high for DOL/BLS figures (primary), medium for Fed items (one secondary source).</p>
<h2>Sources</h2><ul><li>https://www.theepochtimes.com/business/us-unemployment-claims-rise-modestly-from-57-year-low-6135279</li><li>https://www.dol.gov/ui/data.pdf</li><li>https://www.bls.gov/news.release/empsit.nr0.htm</li><li>https://www.bls.gov/news.release/cpi.nr0.htm</li><li>https://www.bls.gov/news.release/realer.nr0.htm</li><li>https://www.centralbanking.com/node/7978186</li><li>https://foxbusiness.com/economy/us-jobs-report-november-2026</li><li>https://www.ibtimes.co.uk/us-employers-cut-jobs-november-labour-market-slowdown-1836798</li><li>AP via https://www.wsbtv.com/news/business/us-unemployment/QI6MGQYM7U4SBOP3BVFHTB4UPE/</li></ul>
<p><small>Note: Epoch Times text was read through a summarizing fetch tool, not verbatim.</small></p></body></html>"""
open(D+"agent-report.html","w").write(html)
md="# Fact check: Epoch Times jobless claims story (2026-12-11)\n\n**Rating: 0 Pinocchios.** All checkable numbers match DOL/BLS: claims 193,000 (+12,000 from 181,000), continuing 1,661,000, payrolls -6,000, UR 4.0%, CPI -0.1% m/m and 3.7% y/y, real hourly earnings -0.7% y/y.\n\n## Claim ledger\n"+"\n".join(f"- {a}: **{b_}** ({c})" for a,b_,c in claims)+"\n\n## Caveats\n4-wk avg fell to 191,750; claims below year-ago 235,000; Thanksgiving seasonal noise on 181k; UR partly from shrinking labor force. Epoch text read via summarizing fetch.\n\n**Confidence:** high for DOL/BLS, medium for Fed items.\n\n## Sources\nDOL data.pdf; BLS empsit, cpi, realer; Central Banking; Fox Business; IBTimes; AP.\nFiles: agent-dashboard.png, agent-report.html\n"
open(D+"agent.md","w").write(md)
