"""lint.py <base>: findings on the lines HEAD adds to base that the upstream main it has merged does not have, and the modules
whose integration tests stopped being run since base, a FAIL line each."""
import re, subprocess, sys


def git(*a):
    return subprocess.run(["git", *a], capture_output=True, text=True, check=True).stdout


def added(ref):
    lines, path = {}, None
    for l in git("diff", "-U0", "--no-color", "--no-ext-diff", "--no-renames", "--diff-filter=d", ref, "HEAD").splitlines():
        if l.startswith("+++ b/"):
            path = l[6:].rstrip("\t")
        elif m := re.match(r"@@ -\S+ \+(\d+)(?:,(\d+))? @@", l):
            lines.setdefault(path, set()).update(range(int(m[1]), int(m[1]) + int(m[2] or 1)))
    return lines


KEPT = re.compile(r"(?://|#) UNVERIFIED: .*\w|// deps:keep ")  # the comments taken: upstream's marker of a guess, on its one line, and its deps tool's
TOML = re.compile(r'''"""(?:\\.|[^\\])*?"""+|\'{3}.*?\'{3,}|"(?:\\.|[^"\\\n])*"|'[^'\n]*'|(#[^\n]*)''', re.S)


def toml(src):
    """The line of each TOML comment. Strings are skipped."""
    return [src.count("\n", 0, m.start()) + 1 for m in TOML.finditer(src) if m[1] and not KEPT.match(m[1])]


def kotlin(src):
    """The line of each Kotlin comment. Strings are skipped; a template's code is read, to its closing brace."""
    out, stack, i, n = [], [], 0, len(src)  # stack: '"' or '\"\"\"' for a string, or the depth of braces in a template
    while i < n:
        top = stack[-1] if stack else None
        if isinstance(top, str):
            if top == '"' and src[i] == "\\":
                i += 2
            elif src.startswith("${", i):
                stack.append(0); i += 2
            elif src.startswith(top, i):
                i += len(top)
                while top == '"""' and i < n and src[i] == '"':
                    i += 1
                stack.pop()
            else:
                i += 1
        elif src.startswith("//", i) or src.startswith("#!", i) and i == 0:
            if src[i] == "/" and not KEPT.match(src, i):
                out.append(src.count("\n", 0, i) + 1)
            i = src.find("\n", i) % (n + 1)
        elif src.startswith("/*", i):
            start, depth = i, 0
            while i < n:
                if src.startswith("/*", i):
                    depth += 1; i += 2
                elif src.startswith("*/", i):
                    depth -= 1; i += 2
                    if not depth:
                        break
                else:
                    i += 1
            first = src.count("\n", 0, start) + 1
            out.extend(range(first, first + src.count("\n", start, i) + 1))
        elif src[i] == '"':
            stack.append('"""' if src.startswith('"""', i) else '"'); i += len(stack[-1])
        elif src[i] == "`":
            i = src.index("`", i + 1) + 1
        elif m := re.compile(r"'(\\u\w{4}|\\.|[^\\'\n])'").match(src, i):
            i = m.end()
        else:
            if stack and src[i] == "{":
                stack[-1] += 1
            elif stack and src[i] == "}":
                if stack[-1]:
                    stack[-1] -= 1
                else:
                    stack.pop()
            i += 1
    if stack:
        raise ValueError("a string or template never ends")
    return out


def unrun(ref):
    """The modules at ref whose integration tests no build compiles or runs: they do not apply the suite."""
    files = git("ls-tree", "-r", "-z", "--name-only", ref).split("\0")
    modules = {f.partition("/src/integration/")[0] for f in files if "/src/integration/" in f}
    applies = lambda m: f"{m}/build.gradle.kts" in files and re.search(r'^\s*id\("integration-test-suite"\)', git("show", f"{ref}:{m}/build.gradle.kts"), re.M)
    return {m for m in modules if not applies(m)}


def main(base):
    new, theirs = added(base), added(git("merge-base", "HEAD", "origin/main").strip())
    ours = {p: lines & theirs.get(p, set()) for p, lines in new.items()}
    bad = []
    for path in sorted(ours):
        read = kotlin if path.endswith((".kt", ".kts")) else toml if path.endswith(".toml") else None
        if ours[path] and read and not path.startswith("api/checks/"):  # ours, never upstream's
            last = None
            for line in read(git("show", f"HEAD:{path}")):
                if line in ours[path]:
                    if last != line - 1:  # a comment of many lines is one finding
                        bad.append(f"lint/comment {path}:{line} adds a comment -> say it in the code's names or the PR text; a guess is one line, UNVERIFIED: <what> (<basis>)")
                    last = line
    deps = subprocess.run([sys.executable, "tools/scripts/check_module_deps.py", "--base", base], capture_output=True, text=True).stdout
    for path, line, text in re.findall(r"^::error file=([^,]+),line=(\d+)::(.*)$", deps, re.M):
        if int(line) in ours.get(path, ()):
            bad.append(f"lint/module-deps {path}:{line} {text}")
    for module in sorted(unrun("HEAD") - unrun(base)):
        bad.append(f'lint/integration-suite {module}/src/integration is run by no build -> add id("integration-test-suite") to {module}/build.gradle.kts')
    for b in bad:
        print("FAIL", b)


if __name__ == "__main__":
    main(sys.argv[1])
