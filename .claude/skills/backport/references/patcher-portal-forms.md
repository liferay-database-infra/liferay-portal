# Give the Patcher Forms

The user fills the **Create Fix** form in Patcher Portal. Give the values of the form in one code block for each branch, one block above the other, so the user can copy each value:

```
Product:          Quarterly Releases
Project Version:  2026.q1.12
Content:          LPD-105885,LPD-103742
Auto Fix:         off
Branch Name:      LPD-105885-LPD-103742-2026.q1.12
GitHub URL:       git@github.com:<github-username>/liferay-portal-ee.git
Workaround:       off
```

- Product is Quarterly Releases for a quarterly target. For a 7.4 update (`7.4.13-u63`), the Product is `DXP 7.4`. Do not use `DXP 7.4 EP2`, `DXP 7.4 EP3`, or a `DXP 7.4 Liferay ...` connector.
- Project Version is the target.
- Content is the LPD keys of the branch, in commit order, with a comma and no space.
- Auto Fix is off, because this skill runs when the auto fix fails.
- Branch Name is the pushed branch, and GitHub URL is the URL of the remote that you pushed to.
- Give a Create Fix block for each conflict fix from Probe the Customer Build too. Above its block, write one line that says why it exists: the fix tag of the build that it extends, each ticket involved with its title, and the file in conflict or the dependency file.
- In the build block, the Tickets List has the keys of each conflict fix.

**Give the output for the level.** For `advanced`, give only the blocks: the Create Fix blocks, the build block, and the conflict fixes when there are some. For `beginner`, give the same blocks first, then the numbered steps: look in the **Fixes** tab for a fix with the same Content and Project Version, and create it only if none exists, wait until each is Complete, add the keys to the build, solve the conflicts, and follow `failed-build.md` if the build fails. Give the place to click and the reason for each step.

**Then give the build block in the same reply.** Read the account and the support ticket from the LPP. Do not ask the user:

```bash
curl -s -u "$JIRA_API_USER:$JIRA_API_TOKEN" \
	"https://liferay.atlassian.net/rest/api/3/issue/<LPP>?fields=customfield_12570,customfield_14683" |
	python3 -c 'import json,sys; f=json.load(sys.stdin)["fields"]; print(f["customfield_12570"], f["customfield_14683"])'
```

- If the account has a build, use **Actions** > **Use as Build Template** on the most recent one. Add the new keys at the end of its Tickets List.
- If not, use **Create Build**.
- Set Project Version to the target, because a template keeps its old version. If the target is not the Affects versions of the LPP, ask the user.
- Add the build after each fix is created.

```
Product:          Quarterly Releases
Project Version:  2026.q1.12
Account Code:     ACME
Support Ticket:   LRHC-000000
Type:             Official
Tickets List:     LPD-105885,LPD-103742,LPD-106119
```
