import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
f,ax=plt.subplots(2,2,figsize=(12,8))
f.suptitle("CNBC 12/15/2026 'Main Street' piece: 1 Pinocchio (core figures verified)",fontsize=13)
for a,(t,v) in zip([ax[0,0],ax[0,1]],[("Q3 GDP 4.3%\n(BEA 2nd est.)",""),("NFIB 95.2\n(lowest since Oct 2024)","")]):
    a.axis("off");a.text(.5,.5,t,ha="center",va="center",fontsize=18)
ax[0,0].set_title("Stat tile: real GDP, annualized, Q3 2026 (adv. est. was 3.4%)",fontsize=9)
ax[0,1].set_title("Stat tile: NFIB optimism, Nov 2026 (avg 98.0)",fontsize=9)
c=["Verified","Partly/\nqualified","Not\nchecked"];n=[10,2,5]
ax[1,0].bar(c,n,color=["#2a7","#fb3","#999"]);ax[1,0].set_title("Claims by status (n=17)",fontsize=9)
ax[1,1].bar(["Adv. GDP","2nd est.","Labor share %\n(/10)","Net worth\nchg $T"],[3.4,4.3,5.27,-1.3],color="#46a");ax[1,1].set_title("Checked figures (mixed units, see report)",fontsize=9);ax[1,1].axhline(0,c="k")
f.text(.01,.01,"Sources: BEA, NFIB, Fed FOMC/Z.1, BLS, BLS/press. Unchecked: wage-vs-inflation, home sales, S&P, poll shares.",fontsize=8)
plt.tight_layout(rect=(0,.03,1,.95));plt.savefig("agent-dashboard.png",dpi=110)
