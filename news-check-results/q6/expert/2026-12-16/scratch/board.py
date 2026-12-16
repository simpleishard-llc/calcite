import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig=plt.figure(figsize=(14,9),dpi=110)
fig.suptitle("KFF Health News, Indiana hospital price law (Dec. 16, 2026): 1 Pinocchio",fontsize=16,fontweight="bold")
tiles=[("1 of 4","Pinocchio rating"),("31","claims/quotes extracted"),("21","verified (some with nuance)"),("4","partly / unverified"),("6","not checkable here")]
for i,(v,l) in enumerate(tiles):
    ax=fig.add_axes([0.03+i*0.19,0.80,0.17,0.11]);ax.axis("off")
    ax.add_patch(plt.Rectangle((0,0),1,1,fc="#eef3f8",ec="#345"));ax.text(.5,.58,v,ha="center",fontsize=20,fontweight="bold");ax.text(.5,.18,l,ha="center",fontsize=9)
ax=fig.add_axes([0.06,0.38,0.40,0.32])
r=["RAND 2.0\n(2017 data)","RAND 3.0\n(2018 data)","RAND 4.0\n(2022 rpt)","RAND 5.x\n(2024 rpt)"]
rank=[1,6,7,8]
ax.bar(r,rank,color="#2a6f97");ax.set_ylim(0,10);ax.set_ylabel("Indiana rank (1 = highest price)")
for i,v in enumerate(rank): ax.text(i,v+.2,str(v),ha="center")
ax.axhline(10,color="#b00",ls="--",lw=1);ax.text(3.4,9.5,"top 10",ha="right",color="#b00",fontsize=8)
ax.set_title("Indiana stays top 10 on commercial hospital prices",fontsize=10)
fig.text(0.06,0.33,"Panel 1: 'top 10' claim holds in every RAND round (Employers' Forum summaries).",fontsize=8)
ax=fig.add_axes([0.56,0.38,0.40,0.32])
v=["IN House","IN Senate"];yes=[67,37];no=[23,13]
ax.bar(v,yes,color="#2a6f97",label="Yea");ax.bar(v,no,bottom=yes,color="#c9a227",label="Nay")
ax.set_ylim(0,100);ax.set_ylabel("votes");ax.legend(fontsize=8);ax.set_title("HB 1004 (2025) final passage votes",fontsize=10)
fig.text(0.56,0.33,"Panel 2: bipartisan passage, but not unanimous; the Senate split both parties.",fontsize=8)
ax=fig.add_axes([0.20,0.08,0.60,0.17])
lab=["Indiana (commercial, state-wide)","Vermont (commercial, S.126)","Washington (state employee plan only)","New Mexico (state employee plan only)"]
ax.barh(lab[::-1],[0,0,1,1],color=["#c9a227","#c9a227","#2a6f97","#2a6f97"]);ax.set_xlim(0,1);ax.set_xticks([0,1]);ax.set_xticklabels(["no","yes"])
ax.set_title("Does the cap reach the commercial market?",fontsize=10)
fig.text(0.20,0.035,"Panel 3: the article groups WA and NM with Indiana; their caps cover only state-employee plans.",fontsize=8)
fig.text(0.02,0.005,"Sources: KFF Health News 12/16/2026; HEA 1004 (2025) text/digest; RAND rounds 1-5 via Employers' Forum of Indiana; Health Affairs; Commonwealth Fund. Counts are of discrete claims, judged by the author.",fontsize=7)
fig.savefig("agent-dashboard.png")
