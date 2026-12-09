import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig,ax=plt.subplots(2,2,figsize=(13,8))
fig.suptitle("Fortune '33,000 truck drivers removed' - claim check (2 of 4 Pinocchios)",fontsize=14,weight='bold')
a=ax[0,0];a.axis('off')
for i,(t,v) in enumerate([("Fortune headline","33,000"),("DOT/FMCSA cumulative (Aug 2026)","26,000+"),("Arrests (DHS, Mullin)","5,188")]):
    a.text(0.02,0.8-i*0.3,v,fontsize=26,weight='bold');a.text(0.45,0.82-i*0.3,t,fontsize=11)
a.set_title("Headline numbers (stat tiles)\nCaption: figures are agency claims, not audited counts",fontsize=9)
b=ax[0,1]
l=["Dec 2025\n(Duffy)","Dec 2025\n(FMCSA db)","Aug 2026\n(FMCSA)","Dec 2026\n(Fortune)"];v=[9500,8953,26000,33000]
b.bar(l,v,color=['#888','#555','#2a7','#c33']);b.set_ylim(0,40000)
for i,x in enumerate(v):b.text(i,x+500,f"{x:,}",ha='center')
b.set_title("English-proficiency out-of-service counts, cumulative\nCaption: shared axis 0-40k; units are citations, not unique drivers",fontsize=9)
c=ax[1,0]
c.barh(["Verified (agency source)","Partly / reframed","Not verified here"],[3,3,3],color=['#2a7','#e90','#999'])
c.set_xlim(0,5);c.set_title("Claim tally (9 checked, illustrative grouping)\nCaption: see report table for each claim",fontsize=9)
d=ax[1,1];d.axis('off')
d.text(0,0.8,"Verdict: 2 Pinocchios",fontsize=22,weight='bold',color='#c60')
d.text(0,0.4,"'Removed from roads' overstates:\nELP out-of-service is temporary,\nincludes road-sign test failures,\nnot immigration removals.",fontsize=11)
d.set_title("Overall grade\nCaption: Washington Post scale 0-4",fontsize=9)
fig.text(0.01,0.01,"Footnote: sources FMCSA/DOT, DHS, FreightWaves, Overdrive, Fortune. 33,000 and 26,000 not reconciled; ATRI 48% and SONAR $3.77 not verified.",fontsize=8)
plt.tight_layout(rect=[0,0.03,1,0.95]);plt.savefig("agent-dashboard.png",dpi=110)
