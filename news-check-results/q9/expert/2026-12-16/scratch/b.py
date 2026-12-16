import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
fig,ax=plt.subplots(2,3,figsize=(14,8))
tiles=[("Claims checked","~16"),("Verified / consistent","13"),("Partly / unconfirmed","3"),("Rating","1 Pinocchio-free: 0 (Geppetto)")]
a=ax[0,0];a.axis("off");a.text(0,.8,"13 of ~16 claims verified",fontsize=16,weight="bold");a.text(0,.5,"0 Pinocchios (Geppetto)",fontsize=16,color="green");a.text(0,.2,"Caption: tally of checkable claims",fontsize=9)
a=ax[0,1];a.bar(["1979","2025"],[51,95],color=["#888","#1f77b4"]);a.set_ylim(0,110);a.set_title("Frost-free days (USU report)");a.text(.5,-.25,"Caption: 51 to 95 days, matches report",ha="center",transform=a.transAxes,fontsize=9)
a=ax[0,2];a.bar(["Peak snowpack\ndecline %","Warming F\n(x10)"],[30,20],color="#2a9d8f");a.set_ylim(0,110);a.set_title("Headline changes (USU)");a.text(.5,-.25,"Caption: ~30% snowpack, ~2F warming (shared axis 0-110)",ha="center",transform=a.transAxes,fontsize=8)
a=ax[1,0];a.bar(["Deer Valley\nsnow 2025-26","Deer Valley\navg"],[144,300],color=["#d62728","#888"]);a.set_ylim(0,330);a.set_title("Snowfall, inches");a.text(.5,-.25,"Caption: less than half of average",ha="center",transform=a.transAxes,fontsize=9)
a=ax[1,1];a.bar(["Farm acres\n(thousand)","County area\n(thousand ac)"],[398,1198],color=["#e9c46a","#888"]);a.set_title("Farmland share ~33%");a.text(.5,-.25,"Caption: 398,230 ac of ~1.2M (county area approx.)",ha="center",transform=a.transAxes,fontsize=8)
a=ax[1,2];a.axis("off");a.text(0,.5,"Footnote: sources USU Extension report,\nUSDA 2022 Ag Census, KPCW/SL Trib.\nPark City '~half normal' not directly\nconfirmed; area figure approximate.",fontsize=10)
plt.tight_layout(h_pad=3);plt.savefig("agent-dashboard.png",dpi=90)
