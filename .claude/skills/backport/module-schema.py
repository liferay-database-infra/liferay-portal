#!/usr/bin/env python3
"""Check one schema version of a module against each later release.

A patch leaves a version number in the database. Each later release must have
an upgrade path from that number to the version that it needs. This script
reads the upgrade step registrator and the bnd.bnd of the module on each later
release, and follows the path the way UpgradeExecutor does.

Results for each ref:
	PASS   the database gets to the version that the release needs
	STOPS  the upgrade stops, or it has more than one possible end
	SKIPS  the database arrives, but it never runs a step that the start
	       release does not have either
	CHECK  the script cannot decide: read the registrator

It is read-only: it changes no file, no branch, and no tag. It downloads the
commits that the repo does not have. It does not prove that a step works. For
that, run upgrade_check.sh.

Usage:
	python3 <skill-dir>/module-schema.py --from REF --module PATH
		--number VERSION [--ref REF...] [--remote NAME] [--repo PATH]

Example:
	python3 <skill-dir>/module-schema.py --from 2026.q3.0
		--module modules/apps/segments/segments-service
		--number 4.1.1 --remote <ee-remote>

With no --ref, it takes from the remote each released tag after --from, the
release branch of that quarter and of each later quarter, and master.

Exit code: 0 all PASS, 1 a STOPS, SKIPS, or CHECK, 2 it could not run.
"""

import argparse
import collections
import re
import subprocess
import sys

BRANCH = re.compile(r"^release-(\d{4})\.q(\d)$")
STEP = re.compile(r"\bnew\s+([\w.\s]+?)\s*\(|\b([A-Z]\w*\.\w+)\s*\(")
TAG = re.compile(r"^(\d{4})\.q(\d)\.(\d+)$")

Edge = collections.namedtuple("Edge", "start end steps")


class Problem(Exception):
	pass


def git(repo, *args):
	result = subprocess.run(
		["git", "-C", repo, *args], capture_output=True, text=True)

	if result.returncode:
		raise Problem("git %s: %s" % (args[0], result.stderr.strip()))

	return result.stdout


def version_key(version):
	return tuple(int(part) for part in version.split(".")[:3])


def strip_comments(source):
	return re.sub(
		r'("(?:\\.|[^"\\])*")|//[^\n]*|/\*.*?\*/',
		lambda match: match.group(1) or " ", source, flags=re.S)


def split_arguments(source, index):
	"""The arguments of the call whose first character is at the index."""

	arguments, depth, quoted, start = [], 0, False, index

	while index < len(source):
		char = source[index]

		if quoted:
			if char == "\\":
				index += 1
			elif char == '"':
				quoted = False
		elif char == '"':
			quoted = True
		elif char in "([{":
			depth += 1
		elif char in ")]}":
			if not depth:
				return arguments + [source[start:index].strip()]

			depth -= 1
		elif char == "," and not depth:
			arguments.append(source[start:index].strip())
			start = index + 1

		index += 1

	raise Problem("a register call has no end")


def parse_registrator(source):
	"""The edges, and the calls whose versions are not plain strings."""

	source = strip_comments(source)
	edges, unread = [], []

	for match in re.finditer(r"\b\w*[rR]egistry\s*\.\s*register\s*\(", source):
		arguments = split_arguments(source, match.end())
		versions = [
			re.fullmatch(r'"([0-9]+(?:\.[0-9]+)*)"', argument)
			for argument in arguments[:2]]

		if len(versions) < 2 or not all(versions):
			unread.append(" ".join(arguments[0].split())[:60])

			continue

		steps = tuple(
			re.sub(r"\s", "", found.group(1) or found.group(2))
			for argument in arguments[2:]
			for found in [STEP.search(argument)] if found)

		edges.append(Edge(versions[0].group(1), versions[1].group(1), steps))

	return edges, unread


def is_dummy(edge):
	return bool(edge.steps) and all(
		step.split(".")[-1] == "DummyUpgradeStep" for step in edge.steps)


def shortest_paths(edges, number):
	"""One shortest path to each end that the number can get to."""

	paths, queue = {number: []}, collections.deque([number])

	while queue:
		node = queue.popleft()

		for edge in edges:
			if edge.start == node and edge.end not in paths:
				paths[edge.end] = paths[node] + [edge]
				queue.append(edge.end)

	starts = {edge.start for edge in edges}

	return [
		path for end, path in paths.items() if path and end not in starts]


def judge(number, required, edges, unread, known):
	"""The result and its reason. known: the (end, steps) of the start release."""

	if unread:
		return "CHECK", "cannot read the versions of: " + "; ".join(unread)

	if not edges:
		return "CHECK", "the registrator has no register call"

	if required is None:
		return "CHECK", "bnd.bnd has no Liferay-Require-SchemaVersion"

	paths = shortest_paths(edges, number)

	if len(paths) > 1:
		return "STOPS", "more than one possible end: " + ", ".join(
			path[-1].end for path in paths)

	path = paths[0] if paths else []
	end = path[-1].end if path else number

	if version_key(required) > version_key(end):
		return "STOPS", "gets to %s, but the release needs %s" % (end, required)

	if version_key(number) > version_key(required):
		return "CHECK", "the release needs only %s, a lower version" % required

	skipped = [
		edge for edge in edges
		if edge not in path and (edge.end, edge.steps) not in known and
		not is_dummy(edge)]

	if skipped:
		return "SKIPS", "never runs " + "; ".join(
			"%s -> %s %s" % (edge.start, edge.end, ", ".join(edge.steps))
			for edge in skipped)

	if not path:
		return "PASS", "already at %s, no step runs" % number

	return "PASS", " -> ".join([number] + [edge.end for edge in path])


def later_refs(names, start):
	"""The refs after the start, in the order of the releases."""

	match = TAG.match(start) or BRANCH.match(start)

	if not match:
		raise Problem("--from is not a release: give each --ref")

	quarter = (int(match.group(1)), int(match.group(2)))
	first = int(match.group(3)) if TAG.match(start) else None
	found = []

	for name in names:
		tag, branch = TAG.match(name), BRANCH.match(name)

		if tag:
			key = tuple(int(part) for part in tag.groups())

			if key[:2] > quarter or (
				key[:2] == quarter and first is not None and key[2] > first):

				found.append((key, name))
		elif branch and name != start:
			key = tuple(int(part) for part in branch.groups())

			if key >= quarter:
				found.append((key + (float("inf"),), name))

	return [name for _, name in sorted(found)] + ["master"]


def remote_refs(repo, remote):
	refs = {}

	for line in git(
		repo, "ls-remote", remote, "refs/heads/master",
		"refs/heads/release-*", "refs/tags/20*").splitlines():

		sha, name = line.split("\t")

		if not name.endswith("^{}"):
			refs[name.split("/", 2)[2]] = (sha, name)

	return refs


def resolve(repo, remote, start, wanted):
	"""The commit of each ref. A ref that the remote does not have is local."""

	refs = remote_refs(repo, remote) if remote else {}
	names = wanted or later_refs(refs, start)
	missing, commits = [], {}

	for name in [start] + names:
		if name not in refs:
			commits[name] = git(
				repo, "rev-parse", "--verify", name + "^{commit}").strip()

			continue

		commits[name] = refs[name][0]

		if subprocess.run(
			["git", "-C", repo, "cat-file", "-e", refs[name][0] + "^{tree}"],
			capture_output=True).returncode:

			missing.append(refs[name][1])

	if missing:
		print("downloads %d refs" % len(missing), flush=True)
		git(
			repo, "fetch", "--no-tags", "--no-write-fetch-head", "--quiet",
			remote, *missing)

	return names, commits


def read_module(repo, commit, module):
	files = git(
		repo, "ls-tree", "-r", "--name-only", commit, "--",
		module + "/").splitlines()
	registrators = [
		name for name in files
		if re.search(r"/src/main/.*UpgradeStepRegistrator\.java$", name)]

	if len(registrators) != 1:
		raise Problem("%d upgrade step registrators" % len(registrators))

	edges, unread = parse_registrator(
		git(repo, "show", commit + ":" + registrators[0]))
	required = re.search(
		r"^Liferay-Require-SchemaVersion:\s*([0-9.]+)",
		git(repo, "show", commit + ":" + module + "/bnd.bnd"), re.M)

	return required and required.group(1), edges, unread


def main(argv=None):
	parser = argparse.ArgumentParser(
		description=__doc__,
		formatter_class=argparse.RawDescriptionHelpFormatter)

	parser.add_argument("--from", dest="start", required=True)
	parser.add_argument("--module", required=True)
	parser.add_argument("--number", required=True)
	parser.add_argument("--ref", action="append", default=[])
	parser.add_argument("--remote")
	parser.add_argument("--repo", default=".")

	options = parser.parse_args(argv)

	if not re.fullmatch(r"\d+\.\d+\.\d+", options.number):
		parser.error("--number must be like 4.1.1")

	if not options.ref and not options.remote:
		parser.error("give --remote, or each --ref")

	module = options.module.rstrip("/")

	try:
		names, commits = resolve(
			options.repo, options.remote, options.start, options.ref)
		_, edges, _ = read_module(
			options.repo, commits[options.start], module)
	except Problem as problem:
		print("ERROR %s" % problem, file=sys.stderr)

		return 2

	# A later release can give a step a new start version, for example after an
	# empty step. Thus a step is known by its end version and its classes.
	known = {(edge.end, edge.steps) for edge in edges}
	bad = 0

	print("%s at %s, after %s" % (module, options.number, options.start))

	for name in names:
		try:
			result, reason = judge(
				options.number, *read_module(
					options.repo, commits[name], module), known)
		except Problem as problem:
			result, reason = "CHECK", str(problem)

		bad += result != "PASS"

		print("%-5s %-18s %s" % (result, name, reason))

	print("%d refs, %d not PASS" % (len(names), bad))

	return 1 if bad else 0


if __name__ == "__main__":
	sys.exit(main())
