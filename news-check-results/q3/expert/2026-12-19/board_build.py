import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig=plt.figure(figsize=(14,9.5),dpi=110)
fig.suptitle("HousingWire 'single-family starts 2027 forecast' (Dec 17, 2026): 1 Pinocchio",fontsize=15,fontweight="bold")
tiles=[("786k","SF starts Nov (SAAR)\nCensus: confirmed"),("-15.4%","SF starts y/y\nconfirmed"),("-6.5%","SF starts m/m\n(CI +/-10.2: not signif.)"),("-3.2%","Median new-home price y/y (Oct)\nCI +/-9.2: not signif."),("1 of 4","Pinocchios\n(overall grade)")]
for i,(v,c) in enumerate(tiles):
    ax=fig.add_axes([0.03+i*0.19,0.80,0.17,0.12]);ax.axis("off")
    ax.add_patch(plt.Rectangle((0,0),1,1,color="#eef3f8",transform=ax.transAxes))
    ax.text(.5,.62,v,ha="center",fontsize=22,fontweight="bold",color="#1f4e79");ax.text(.5,.15,c,ha="center",fontsize=8)
# panel 1 checked claims by status
ax=fig.add_axes([0.06,0.40,0.40,0.32])
labs=["Verified exact","Verified, context needed","Partly / conflicting","Not checkable here"]
vals=[11,2,4,5]
ax.barh(labs,vals,color=["#2e7d32","#9ccc65","#f9a825","#9e9e9e"]);ax.invert_yaxis();ax.set_xlim(0,12)
for i,v in enumerate(vals): ax.text(v+.1,i,str(v),va="center")
ax.set_title("Claims by verdict (n=22)",fontsize=10)
fig.text(0.06,0.36,"Panel 1: Census figures check out; shaky items are secondary attributions.",fontsize=8)
# panel 2 SF starts yoy shared axis 
ax=fig.add_axes([0.56,0.40,0.38,0.32])
x=["Nov 2025","Oct 2026","Nov 2026"];y=[929,841,786]
ax.bar(x,y,color=["#90a4ae","#90a4ae","#c62828"]);ax.set_ylim(0,1000)
for i,v in enumerate(y): ax.text(i,v+10,str(v),ha="center")
ax.set_ylabel("Thousand units, SAAR");ax.set_title("Single-family starts (Census Table 3a)",fontsize=10)
fig.text(0.56,0.36,"Panel 2: 929k -> 786k = -15.4% y/y; 841k -> 786k = -6.5% m/m.",fontsize=8)
# panel 3 2027 forecasts SF starts, pct
ax=fig.add_axes([0.06,0.08,0.40,0.22])
f=["Fannie (total*)","NAHB","Realtor.com","Goldman"];p=[-0.9,-2.1,-2.5,-3.33]
ax.barh(f,p,color="#5c6bc0");ax.set_xlim(-6,0);ax.invert_yaxis()
for i,v in enumerate(p): ax.text(v-.1,i,f"{v}%",va="center",ha="right",fontsize=8)
ax.set_title("2027 forecast change (article's figures)",fontsize=10)
fig.text(0.06,0.03,"Panel 3: Realtor.com, Goldman, NAHB (~2%, Dietz) confirmed; Fannie unverified. Marketplace cites NAHB -5%.",fontsize=8)
# panel 4 y/y changes
ax=fig.add_axes([0.56,0.08,0.38,0.22])
c=["SF permits","SF completions","SF starts","Under constr."];d=[-18.2,-26.4,-15.4,-1.2]
ax.barh(c,d,color="#c62828");ax.set_xlim(-30,0);ax.invert_yaxis()
for i,v in enumerate(d): ax.text(v-.3,i,f"{v}%",va="center",ha="right",fontsize=8)
ax.set_title("Nov 2026 y/y change, Census (all confirmed)",fontsize=10)
fig.text(0.56,0.03,"Panel 4: recomputed from Census Tables 1a, 3a, 4a, 5a.",fontsize=8)
fig.text(0.5,0.005,"Footnote: Census NRC CB26-201 (Dec 17, 2026), NAHB, Marketplace, RealEstateNews, Pew, Freddie Mac. SAAR = seasonally adjusted annual rate. *Fannie figure is total starts.",ha="center",fontsize=7)
fig.savefig("agent-dashboard.png")
