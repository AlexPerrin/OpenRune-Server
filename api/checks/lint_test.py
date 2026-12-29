"""What lint.py says of the comments a commit adds, in a repository of its own."""
import os, re, subprocess, sys, tempfile, unittest

LINT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "lint.py")


def refused(name, before, after):
    """The lines of the file on which the lint refuses a comment, once a commit makes `after` of `before`."""
    with tempfile.TemporaryDirectory() as d:
        env = {"PATH": os.environ["PATH"], "HOME": d, "GIT_CONFIG_NOSYSTEM": "1", **{f"GIT_{who}_{k}": "lint" for who in ("AUTHOR", "COMMITTER") for k in ("NAME", "EMAIL")}}
        run = lambda *a: subprocess.run(a, cwd=d, env=env, capture_output=True, text=True, check=True).stdout
        run("git", "init", "-q")
        for text in (before, after):
            with open(os.path.join(d, name), "w") as f:
                f.write(text)
            run("git", "add", name)
            run("git", "commit", "-q", "-m", "x")
        run("git", "update-ref", "refs/remotes/origin/main", "HEAD^")
        return [int(n) for n in re.findall(rf"^FAIL lint/comment {re.escape(name)}:(\d+) ", run(sys.executable, LINT, "HEAD^"), re.M)]


class Comments(unittest.TestCase):
    def holds(self, name, before, cases):
        for added, lines in cases.items():
            with self.subTest(file=name, added=added):
                self.assertEqual(refused(name, before, before + added), lines)

    def test_kotlin(self):
        self.holds("A.kt", "// theirs\nval a = 1\n", {
            "// UNVERIFIED: the delay (guess)\nval b = 2\n": [],
            "val b = 2 // UNVERIFIED: the delay\n": [],
            "// UNVERIFIED: the delay (guess)\n// UNVERIFIED: the sound (wiki)\n": [],
            'val b = "// no comment"\n': [],
            "// the delay\n": [3],
            "// UNVERIFIED:\n": [3],
            "// UNVERIFIED: \n": [3],
            "// UNVERIFIED: ...\n": [3],
            "// UNVERIFIED the delay\n": [3],
            "// unverified: the delay\n": [3],
            "//UNVERIFIED: the delay\n": [3],
            "// The delay. UNVERIFIED: how long\n": [3],
            "// UNVERIFIED: the delay,\n// which goes on\n// and on\n": [4],
            "/* UNVERIFIED: the delay */\n": [3],
            "/** UNVERIFIED: the delay */\n": [3],
            "/*\n// UNVERIFIED: the delay\n*/\n": [3],
        })

    def test_toml(self):
        self.holds("a.toml", "# theirs\na = 1\n", {
            "# UNVERIFIED: the sound (shared door default)\nb = 2\n": [],
            "b = 2 # UNVERIFIED: the sound\n": [],
            "b = \"#ff0000 \\\" # no\"\nc = '# no'\n": [],
            'b = """\n# no "quoted"\n"""\nc = \'\'\'\n# no\n\'\'\'\n': [],
            'b = ""\nc = "" # the sound\n': [4],
            "# the sound\n": [3],
            "b = 2 # the sound\n": [3],
            "# UNVERIFIED:\n": [3],
            "# UNVERIFIED: the sound,\n# which goes on\n": [4],
            "## UNVERIFIED: the sound\n": [3],
        })


if __name__ == "__main__":
    unittest.main()
