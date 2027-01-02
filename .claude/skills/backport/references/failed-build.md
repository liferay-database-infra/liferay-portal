# Failed Build or Failed Fix

If the build or a fix has the Patcher Status **Failed**, find the error in the Jenkins log of the build page. The `fixpack-builder-agent(production)` job merges the fixes. The `fixpack-builder-hotfix-7x(production)` job compiles the hotfix, so a compile error is in that log.

Then read the Patcher Troubleshooting Guide: https://liferay.atlassian.net/wiki/spaces/SUPPORT/pages/1956577726/Patcher+Troubleshooting+Guide

1. Always read the live page. The team adds new entries to it, so do not use a copy from memory or from an earlier session.
1. The page is about 83 KB. Read it with `getConfluencePage` (cloudId `liferay.atlassian.net`, pageId `1956577726`, markdown), save the body to a file, and grep the `##` headings and the error text. Read only the section that matches.
1. If an entry matches, apply its solution. Usually the solution is to add a ticket to the Tickets List of the build, then use **Actions** > **Build** again.
1. If the error is an infrastructure fault (`Permission denied (publickey)`, a git clone error, a network timeout, a stopped agent), the fixes did not cause it. Compare the time of the failure with GitHub status (https://www.githubstatus.com). Convert the Jenkins time (Pacific) to UTC first. If a Git Operations incident covers that time, build again after GitHub resolves it. If not, build again one time, and note the Jenkins node.
1. If the hotfix fails in `compileJava`, check out the fix tag and run `gradlew compileJava --offline -q` in the module that fails. It gives the real error in seconds, also when the pasted log has only the last 100 lines. A compile shows only the first error, so fix one error, then compile again. `patcher-build-probe.sh` finds only merge conflicts, not missing symbols.
1. If no entry matches, or the infrastructure fault comes back, ask in #help-patching (https://liferay.slack.com/archives/CKZRB4EPK). Give the build ID, the job number, the node, and the error lines.

The companion page CSE Hotfix Building and Troubleshooting Walk-through explains each Patcher Status: https://liferay.atlassian.net/wiki/spaces/SUPPORT/pages/3183673479/CSE+Hotfix+Building+and+Troubleshooting+Walk-through

**Give the output for the level.** For `advanced`, give only the guide entry that matches, its link, and the action. For `beginner`, give the same first, then the numbered steps: where to find the Jenkins log on the build page, how to search the guide for the error, and when to ask in #help-patching. Give the place to click and the reason for each step.
