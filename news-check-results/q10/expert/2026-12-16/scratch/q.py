import requests,time,json,sys
def get(p):
    for i in range(6):
        r=requests.get("https://lda.gov/api/v1/filings/",params=p,timeout=60)
        if r.status_code==200: return r.json()
        time.sleep(5*(i+1))
    return {"count":"ERR %s"%r.status_code}
out={}
for y in (2024,2025,2026):
    for q in ("litigation funding","litigation finance","litigation financing","third party litigation funding"):
        out[f"{y}|{q}"]=get({"filing_year":y,"filing_specific_lobbying_issues":q,"page_size":1})["count"]; time.sleep(1)
    for c in ("Google","Alphabet","Samsung"):
        d=get({"filing_year":y,"client_name":c,"filing_specific_lobbying_issues":"litigation","page_size":25}); time.sleep(1)
        out[f"{y}|client {c}"]=(d["count"],sorted({r['client']['name'] for r in d.get('results',[])}))
print(json.dumps(out,indent=1)); json.dump(out,open("lda.json","w"))
