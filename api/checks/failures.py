"""failures.py <log> <module folder>...: what failed in the last run of the tests, as folder, task, class, name, message, tab between.
Test sources that do not compile are one row of their module, by the first error in the log; its class is `*`, all the tests of the task."""
import glob, os, re, sys, xml.etree.ElementTree as X

def clean(message): return " ".join((message or "").split())[:200]

seen = set()
with open(sys.argv[1], errors="replace") as log:
    for file, message in re.findall(rf"(?m)^e: (?:file://)?{re.escape(os.getcwd())}/(\S+?)(?::(?=\d)| )(.*)$", log.read()):
        folder, _, source = file.partition("/src/")
        task = source.split("/")[0]
        if (folder, task) not in seen:
            seen.add((folder, task))
            print(folder, task, "*", f"{folder} compiles its {task} sources", clean(f"{source}:{message}"), sep="\t")
for folder in sys.argv[2:]:
    for path in sorted(glob.glob(f"{glob.escape(folder)}/build/test-results/*/*.xml")):
        for case in X.parse(path).iter("testcase"):
            for f in [*case.findall("failure"), *case.findall("error")][:1]:
                print(folder, path.split("/")[-2], case.get("classname"), case.get("name"), clean(f.get("message")), sep="\t")
