#!/usr/bin/env python3
"""Pick a Honeycomb revision for each AOSP project from its ICS history.

Usage: find_honeycomb.py platform/libcore [more projects...] > pins.tsv

Prints project, commit, commit date and matching rule, tab separated.
Picks are candidates: nothing here proves the projects build together.
"""
import os
import re
import subprocess
import sys
import tempfile

AOSP = os.environ.get("AOSP", "https://android.googlesource.com/")
ICS_TAG = "android-4.0.1_r1"
# Android 3.2 shipped mid-July 2011.
CUTOFF = "2011-07-15"


def git(*args):
    return subprocess.run(
        ["git", *args], check=True, capture_output=True, text=True, errors="replace"
    ).stdout


def pick(repo):
    """Return (sha, rule) for the best Honeycomb candidate, or None."""
    log = git("-C", repo, "log", "--date-order", "-z", "--format=%H%x09%P%x09%s", ICS_TAG)
    # Subjects can contain characters that splitlines() treats as line breaks.
    commits = [record.split("\t", 2) for record in log.split("\0") if record]

    def reconciled(branch):
        # A reconcile lists its branches in the same order as its parents after the first.
        for _, parents, subject in commits:
            if not subject.startswith("Reconcile with "):
                continue
            names = subject.removeprefix("Reconcile with ").split()
            parents = parents.split()
            if branch in names and len(parents) == len(names) + 1:
                return parents[names.index(branch) + 1], f"reconcile {branch}"
        return None

    for branch in ("honeycomb-LTE-release", "honeycomb-mr2-release"):
        if found := reconciled(branch):
            return found

    # "am ... (-s ours)" subjects quote a merge without being on that branch.
    for sha, _, subject in commits:
        if subject.startswith("Merge ") and subject.endswith(("into honeycomb-LTE", "into honeycomb-mr2")):
            return sha, "merge into " + subject.rsplit(" ", 1)[1]

    # Older than the two branches above, so only used when neither exists.
    if found := reconciled("honeycomb-release"):
        return found

    # Low confidence: the mainline as of the cutoff may hold non-Honeycomb work.
    sha = git("-C", repo, "log", "-1", "--first-parent", f"--until={CUTOFF}T23:59:59Z", "--format=%H", ICS_TAG).strip()
    return (sha, f"date guess {CUTOFF}") if sha else None


def main(projects):
    unresolved = 0
    for project in projects:
        with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as repo:
            try:
                git("clone", "-q", "--bare", "--filter=tree:0", "--single-branch", "--branch", ICS_TAG, AOSP + project, repo)
                found = pick(repo)
                if found:
                    sha, rule = found
                    date = git("-C", repo, "log", "-1", "--format=%cs", sha).strip()
            except subprocess.CalledProcessError as error:
                print(f"{project}: {error.stderr.strip()}", file=sys.stderr)
                unresolved += 1
                continue
        if found:
            print(project, sha, date, rule, sep="\t", flush=True)
        else:
            print(f"{project}: no rule matched", file=sys.stderr)
            unresolved += 1
    return 1 if unresolved else 0


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    sys.exit(main(sys.argv[1:]))
