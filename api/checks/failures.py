"""failures.py <module folder>...: each failed test of the last run, as folder, task, class, name, message, tab between."""
import glob, sys, xml.etree.ElementTree as X

for folder in sys.argv[1:]:
    for path in sorted(glob.glob(f"{glob.escape(folder)}/build/test-results/*/*.xml")):
        for case in X.parse(path).iter("testcase"):
            for f in [*case.findall("failure"), *case.findall("error")][:1]:
                message = " ".join((f.get("message") or "").split())[:200]
                print(folder, path.split("/")[-2], case.get("classname"), case.get("name"), message, sep="\t")
