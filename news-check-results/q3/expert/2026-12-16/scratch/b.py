import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig=plt.figure(figsize=(14,9))
fig.suptitle("Fortune 12/16/2026 Social Security story: 1 Pinocchio (mostly accurate, context missing)",fontsize=14,weight="bold")
tiles=[("Aug 2033","PWBM combined depletion (Dec)"),("Feb 2035","PWBM June date"),("Q3 2034","Trustees combined"),("6.30%","PWBM 75-yr gap")]
for i,(a,b) in enumerate(tiles):
    fig.text(0.07+i*0.235,0.88,a,fontsize=22,weight="bold");fig.text(0.07+i*0.235,0.85,b,fontsize=9)
ax=fig.add_axes([0.07,0.45,0.4,0.33])
n=["Trustees","CBO","PWBM Jun","PWBM Dec"];v=[4.42,4.57,4.65,6.30]
ax.bar(n,v,color=["#888","#888","#4a7","#c52"]);ax.set_ylim(0,7);ax.set_ylabel("% taxable payroll")
for x,y in zip(n,v):ax.text(x,y+.1,y,ha="center")
fig.text(0.07,0.40,"Panel 1: 75-year shortfall; PWBM Dec is the high outlier.",fontsize=9)
ax=fig.add_axes([0.55,0.45,0.4,0.33])
n=["Trustees\n(combined)","PWBM Jun","PWBM Dec\n(as reported)","Trustees\nOASI only"];v=[83,86,78,78]
ax.bar(n,v,color=["#888","#4a7","#c52","#aaa"]);ax.set_ylim(0,100);ax.set_ylabel("% of cost payable at depletion")
for x,y in zip(n,v):ax.text(x,y+1,y,ha="center")
fig.text(0.55,0.40,"Panel 2: the 78% matches PWBM Dec and Trustees OASI only, not Trustees combined (83%).",fontsize=9)
ax=fig.add_axes([0.07,0.08,0.4,0.22])
n=["Jun","Dec"];v=[19.5,22.1];ax.bar(n,v,color=["#4a7","#c52"]);ax.set_ylim(0,25);ax.set_ylabel("yrs, men at 65")
for x,y in zip(n,v):ax.text(x,y+.3,y,ha="center")
fig.text(0.07,0.03,"Panel 3: PWBM life expectancy, averaged over 2035-2099 (not a single cohort).",fontsize=9)
ax=fig.add_axes([0.55,0.08,0.4,0.22]);ax.axis("off")
ax.text(0,.9,"Claims checked: 16\nVerified: 9\nVerified with caveat: 4\nNot checkable here: 3\n(Smetters quote, NRA 69 = 70%, 60% estimate)",fontsize=11,va="top")
fig.text(0.55,0.03,"Panel 4: claim tally.",fontsize=9)
fig.text(0.01,0.005,"Sources: PWBM Dec 2026 & Jun 2026 outlooks; SSA 2026 Trustees Report; CBO via CRFB; Census Vintage 2025 release.",fontsize=7)
fig.savefig("agent-dashboard.png",dpi=110)
