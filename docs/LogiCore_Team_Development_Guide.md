# LogiCore team development guide

This guide helps a new contributor set up LogiCore, pick one roadmap task, use GitHub Copilot or Codex in VS Code, and deliver a reviewable change. It applies to Windows and macOS. The team uses a plain Java 17 project, with Swing/AWT and MySQL/JDBC planned in later increments. Increment 1 was demonstrated as an in-memory console application. Always inspect the current repository before assuming a later increment has been completed.

## 1. Install the tools

Install the tools in this order. Use the linked official download or setup pages. Install a **JDK**, rather than a Java Runtime Environment alone.

| Tool | Windows | macOS | Check |
| --- | --- | --- | --- |
| [VS Code](https://code.visualstudio.com/download) | Install the Windows user installer. | Download the build for Apple silicon or Intel, open the DMG and move VS Code to Applications. | VS Code opens. |
| [Git](https://git-scm.com/downloads) | Install Git for Windows, then restart VS Code. | Run `git --version` in Terminal and accept the Command Line Tools installation if prompted, or use the official Git installer. | `git --version` prints a version. |
| [OpenJDK 17](https://adoptium.net/temurin/releases/?version=17) | Select Temurin **JDK 17** for the machine architecture and install it. | Select Temurin **JDK 17** for Apple silicon or Intel as appropriate and install it. | `java -version` and `javac -version` both report 17. |
| [Extension Pack for Java](https://code.visualstudio.com/docs/java/java-tutorial) | In VS Code Extensions, search for **Extension Pack for Java** by Microsoft and install it. | Same steps. | Java support appears when `src/app/Main.java` opens. |
| [GitHub account](https://github.com/signup) | Sign in with the account invited to the LogiCore repository. | Same steps. | The account can open the LogiCore repository on GitHub. |
| [GitHub Copilot](https://code.visualstudio.com/docs/copilot/setup) | In VS Code, enable or install GitHub Copilot and sign in with that GitHub account. | Same steps. | Chat opens and answers a question about an open source file. |
| [MySQL Community Server](https://dev.mysql.com/downloads/mysql/) | Install a local server for database tasks. | Install the build matching the Mac's processor for database tasks. | A local connection succeeds. |
| [MySQL Workbench](https://dev.mysql.com/downloads/workbench/) | Install the matching desktop application for schema inspection and SQL work. | Install the matching desktop application for schema inspection and SQL work. | Workbench connects to the local server. |

The team uses Java 17. The project's reference build is OpenJDK `17.0.21.1`, but the installation check is the **Java 17 major version**. If VS Code chooses a different JDK, use its Command Palette action **Java: Configure Java Runtime** and select the installed JDK 17 for this project. The Java extension pack includes optional build and test support; its presence does not change this project's plain `javac` build or create a testing obligation.

Git identity is separate from GitHub sign-in. In VS Code, open **Terminal > New Terminal** and run these once if identity is not already configured:

```text
git config --global user.name "Your Name"
git config --global user.email "your-GitHub-commit-email"
git --version
java -version
javac -version
```

Use the email listed in your [GitHub email settings](https://github.com/settings/emails), including a GitHub no-reply address if you prefer. Do not copy passwords or access tokens into a Git configuration command.

### Optional Codex setup

Teammates with Codex access can install the **Codex** extension through VS Code Extensions, following the [official IDE instructions](https://developers.openai.com/codex/ide). Sign in with the eligible account and open its sidebar. The shared prompts below work with Copilot or Codex. Codex access is not a prerequisite for contributing. Keep only one agent editing a given task in a working tree at a time.

### Local MySQL setup

Each developer uses a **separate database on their own computer**. MySQL Workbench is a client for inspecting and running SQL; MySQL Community Server stores the data. A local database does not synchronize with teammates through Git.

1. Install the server, note the local administrative password and configure a Workbench connection to `localhost` on the port selected during installation, commonly `3306`.
2. Inspect `database/LogiCore_Schema.sql` before executing it. Follow the active increment's agreed database initialization and sample-data instructions. Check whether the file creates a database or assumes one already exists. Never apply a schema script to a teammate's database.
3. Use a separate local development account and schema if the team has agreed their names and privileges. Track that naming choice under `docs/decisions.md` O03. Do not invent a shared password in documentation.
4. Put personal connection details in a local, ignored configuration mechanism when the application introduces JDBC. Keep passwords, database dumps and personal settings out of commits and agent prompts. An example configuration file can document field names without real credentials.
5. Before a schema change, agree with the Java and GUI sub-teams on affected keys, columns and transaction boundaries. Apply the agreed schema version locally and record the required migration or fresh setup steps in the PR.

The current console demo requires no MySQL connection or Connector/J. When JDBC is implemented, obtain [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) as agreed by the team and follow the repository's `lib/` and `.vscode/settings.json` configuration. Confirm the JAR actually appears on the Java classpath before diagnosing application connection errors. Do not add a build system as a side effect of database setup.

## 2. Get the project running

1. Open the LogiCore repository on GitHub. Ask a repository maintainer for contributor access if you cannot push a feature branch. Copy the repository's **Code > HTTPS** URL.
2. In VS Code, open **Source Control > Clone Repository**, paste that URL, choose a local parent directory, and select **Open** when cloning finishes. Open the folder containing `AGENTS.md`, `README.md`, `src/` and `docs/`. Do not initialize a new Git repository inside this clone.
3. Accept the workspace trust prompt only after checking that you cloned the intended repository. Read `README.md` and `AGENTS.md`.
4. Open `src/app/Main.java`, wait for Java indexing, and select **Run** above `main`. Follow the current README or `docs/increments/LogiCore_Increment_1.md` for the console example. Input appears in VS Code's terminal. If a later increment changes the entry point, follow its updated README.
5. Open Source Control and confirm that the branch and repository appear. Generated `bin/`, `out/` and `.class` files should not be staged. Keep the intentionally shared `.vscode/settings.json` if it is tracked.

**Optional compile reference from the repository root.** Use the platform-specific terminal instructions only when needed. These commands create local output and launch the console if compilation succeeds.

Windows PowerShell:

```powershell
$sources = (Get-ChildItem -Path src -Recurse -Filter *.java).FullName
javac -d out $sources
if ($LASTEXITCODE -eq 0) { java -cp out app.Main }
```

macOS Terminal:

```sh
mkdir -p out
find src -name '*.java' -print0 | xargs -0 javac -d out
java -cp out app.Main
```

On macOS, launch `java` only after `javac` succeeds. The console entry point and paths above reflect Increment 1. The source of truth for a newer increment is its actual entry point plus the current README. Keep `out/` out of Git.

## 3. Know which project files answer which question

Read only the parts relevant to your task and check current source before asking an agent to edit it.

| Question | Read |
| --- | --- |
| What is the application's purpose and how does the current build run? | `README.md`, then `src/app/Main.java` and related `src/domain/` classes. |
| What business behavior is required? | `docs/requirements/LogiCore__Business_Process_Analysis_and_MVP_Requirements_v2.md`, by user story and acceptance criterion. |
| What should be built next and what are its prerequisites? | `docs/roadmap.md`, by increment and work-package ID. Distinguish the three cumulative delivery targets. |
| Has a design choice been approved? | `docs/decisions.md`. Observe `ACCEPTED`, `PROPOSED`, `OPEN` and `SUPERSEDED` status. |
| How are agents constrained? | `AGENTS.md` at the repository root. Explicitly direct either agent to read the relevant sections at the start of a task. |
| What is the planned data contract? | `docs/architecture/LogiCore_ERD.md` and `database/LogiCore_Schema.sql`. Check the current implementation separately. |
| How was I1 demonstrated? | `docs/increments/LogiCore_Increment_1.md`. Its historical package references may differ from today's `src/app/` and `src/domain/`. |

If the backlog, roadmap, decision log and code disagree, quote the affected story/decision and file in the PR or team discussion. Resolve a behavior-changing contradiction before merging. The target schema and a planned GUI do not prove that they run today.

## 4. Work on one bounded feature

Use this loop for either Copilot Chat or Codex. In Copilot, use a planning or read-only chat for the first two steps and Agent mode for the approved implementation. In Codex, request read-only analysis first and explicitly authorize edits for the implementation step. Inspect proposed terminal actions before allowing them.

| Step | Contributor action | Expected output |
| --- | --- | --- |
| 1. Pick | Choose one roadmap work package, its story and one observable criterion. Check predecessor work and coordinate ownership with the relevant sub-team. | A task boundary that fits one PR. |
| 2. Explore | Ask the agent to read the relevant source, story, roadmap and decisions **without edits**. | Current behavior, affected files and open decisions. |
| 3. Plan | Ask for business workflow, operations, data changes, file list, integration dependencies and two or three manual cases. | A short plan someone else can review before code changes. |
| 4. Implement | Authorize only the selected slice. Watch the edits and decline unrelated rewrites or new dependencies. | A small diff with explainable methods. |
| 5. Verify | Read the changed code and diff. Compile/run, then manually demonstrate the selected success and rejection cases. Check unchanged state after a rejected operation. | Observed results and an explicit list of what remains unverified. |
| 6. Share | Commit on a feature branch, publish it and open a PR. Request a teammate's review of the business rule and integration boundary. | A PR linked to story/work package, with evidence. |

### Codex model selection in VS Code

Use the following settings as a starting point for LogiCore. Select the model and reasoning effort in Codex when available in your account's model picker.

| Task | Model | Reasoning effort |
| --- | --- | --- |
| Read requirements and roadmap | GPT-6.2 Sol | Medium |
| Explore existing code | GPT-6.2 Sol | Medium |
| Plan a feature | GPT-6.2 Sol | High |
| Implement Java domain logic | GPT-6.2 Sol | High |
| Write SQL queries and schemas | GPT-6.2 Sol | High |
| Implement JDBC transactions | GPT-6.3 Astra | High |
| Build Swing GUI | GPT-6.2 Sol | Medium |
| Debug complex errors | GPT-6.3 Astra | High |
| Review business rules and authorization | GPT-6.3 Astra | High |
| Review Java, SQL and GUI integration | GPT-6.3 Astra | High |
| Compile and check manual results | GPT-6.2 Sol | Medium |
| Update documentation | GPT-6 Luna | Low |
| Write commit messages and PR descriptions | GPT-6 Luna | Low |
| Review screenshots and GUI appearance | GPT-6.1 Terra | Medium |

Use GPT-6.2 Sol at Medium as the default. Choose High for feature planning and implementation of business rules. If a listed model is unavailable, use the closest available model and adjust reasoning effort to the task. Model guidance is available in [OpenAI's model selection guide](https://developers.openai.com/api/docs/guides/model-selection).

**Example task boundary.** In I2, plan the rule for starting preparation of a registered order. Suppose client Alpha has eight `KB-01` cartons on hand and requests four. Registration commits zero; a successful start commits four and leaves four available. Outbound stock is not posted yet. An unauthorized start or a start with insufficient stock leaves the order and stock unchanged. Confirm the exact task ID and acceptance criteria in the current roadmap before editing. This example does **not** authorize US-28 splitting or later shipment behavior.

### Four prompts to reuse

Replace the placeholders before sending. Use the same prompt with either agent. Keep repository file content and generated code in English. A Greek prompt may request a Greek chat explanation while retaining the English repository output.

**Explore, read only**

```text
Read AGENTS.md, the relevant sections of docs/roadmap.md and
docs/decisions.md, and the acceptance criteria for [US-ID] in
docs/requirements/LogiCore__Business_Process_Analysis_and_MVP_Requirements_v2.md.
Inspect the current src/ files involved in [work-package ID]. Do not edit files
or run schema scripts. Explain the current behavior, prerequisites, affected
files and any OPEN decision that changes this task. Distinguish implemented
behavior from the target design.
```

**Plan, read only**

```text
Plan only [work-package ID] / [US-ID], covering [specific criterion]. First
describe the employee's action and visible result. Then list the Java/SQL/GUI
handoffs, files to change, rules to preserve, excluded stories and two or three
manual checks. Do not edit files. Ask if an unresolved decision blocks the
behavior. Keep the plan small enough for one reviewable PR.
```

**Implement an agreed slice**

```text
Implement the agreed [work-package ID] slice for [specific criterion]. Follow
AGENTS.md and applicable ACCEPTED decisions. Change only [paths or classes].
Keep the plain Java 17 project and existing package structure. Do not add a
framework, build tool, automated test suite or unrelated story. Compile when
appropriate, report what you actually ran, and give exact manual demonstration
steps. Before finishing, summarize the changed files and remaining gaps.
```

**Review before committing**

```text
Review my current diff against [US-ID] and [work-package ID]. Do not edit it.
Find incorrect business rules, missing authorization or audit handling,
cross-client stock errors, unplanned schema/UI coupling, generated files or
secrets. Identify the most important issues with file locations, and tell me
which acceptance criteria are demonstrated versus still unverified.
```

When a conversation drifts, restate the work package, the allowed files and the agreed criterion. Start a fresh chat for a different task or when old prompts contradict the current decision. Avoid pasting the entire repository or database dump into every request. Show the agent the relevant story, code and exact error instead. Copilot suggestions and agent edits are proposals until a contributor has inspected them.

## 5. Apply the project's coding rules

- Use Java 17 with named packages and English names, comments, documentation, UI labels and commit messages. Reply in Greek in chat when a teammate prompts in Greek. Preserve actual business data as entered.
- Put console entry points and demo input under `src/app/`, business rules in `src/domain/`, GUI event handling in Swing classes and JDBC work in a separate data access layer when that increment is implemented. An `ActionListener` calls a service; it should not calculate inventory.
- Keep fields private and use constructors and methods to connect objects. Prefer composition and `ArrayList<E>` or `List<E>` where appropriate. Apply inheritance or an interface only for a real shared contract.
- Keep client inventory isolated by client and SKU. Preserve the request's original demand and saved delivery address. Registration does not reserve stock; preparation rechecks availability. A shortage split needs the authorization required by US-28. Later posting and charging must follow the relevant roadmap and decisions.
- Use JDBC `PreparedStatement`, `try-with-resources` and an agreed transaction boundary for related writes. Save the audit event with the successful business write when persistence is active. Reject invalid or unauthorized operations without partial business changes.
- Avoid putting passwords, access tokens, personal connection files, generated `.class` files, `bin/`, `out/` or local database dumps in a commit. Inspect `.gitignore` and the Source Control staged file list. Do not delete the repository's deliberately shared `.vscode/settings.json`.
- The capstone does not require automated unit tests. Compile and demonstrate a small success/rejection pair for the changed rule, plus a repeat or client isolation case when relevant. Report observations accurately.

## 6. Use Git and GitHub through VS Code

The repository already exists. Work from a clone on a feature branch. The labels of VS Code buttons can change between releases; use the corresponding Source Control or Command Palette action.

1. **Update before branching.** Select the main integration branch shown by the repository, usually `main`. In **Source Control > More Actions (...)**, choose **Pull**. Confirm that your working tree has no unrelated edits before switching branches.
2. **Create a task branch.** Click the branch name in the lower status bar, choose **Create new branch**, and name it for the task, such as `feature/f4-preparation-start`. Branch from the updated integration branch. Use the actual roadmap work-package ID.
3. **Make one focused change.** Save files. Open **Source Control**, click each changed file and inspect the diff. Confirm generated files and credentials are absent. If Copilot or Codex changed another person's code, coordinate before committing.
4. **Stage and commit.** Use `+` beside the files intended for this commit. Review **Staged Changes**, enter an English message such as `Add preparation start rule`, then choose **Commit**. Staging and committing are local actions.
5. **Publish.** Select **Publish Branch** or **Push** in Source Control. Complete the GitHub sign-in prompt if shown. Publishing sends the branch to GitHub; it does not merge it into the integration branch.
6. **Open a pull request.** On GitHub, use **Compare & pull request** for your branch, or use the optional [GitHub Pull Requests and Issues extension](https://code.visualstudio.com/docs/sourcecontrol/github). Set the base to the team's integration branch. Include the story and work-package ID, scope, changed files, manual demonstration, database setup/migration steps if any and known gaps. Ask an appropriate teammate to review the Java, SQL or GUI boundary.
7. **Respond and integrate.** Address review comments on the same branch, push again, and let the agreed reviewer/maintainer merge according to team practice. Then switch to the integration branch and **Pull** before creating the next task branch.

Suggested PR description:

```text
Story and work package: US-__ / __
Employee action and visible result:
Scope and files changed:
Manual checks performed and observed results:
Database setup or migration (if applicable):
Unverified criteria or follow-up work:
```

If a branch conflicts with new work on GitHub, fetch or pull and inspect the conflicting files with the contributor who changed them. Keep the intended business rule from both sides, then compile and rerun the affected manual example. Do not force-push shared branches or select **Discard Changes** as a shortcut. On GitHub, a PR review provides a place to record unresolved questions and their resolution.

**Optional terminal reference** from the project root:

```text
git status
git switch main
git pull
git switch -c feature/f4-preparation-start
git add <reviewed-files>
git commit -m "Add preparation start rule"
git push -u origin feature/f4-preparation-start
```

Use the repository's actual integration branch name if different from `main`. Commands shown as references are not required for the normal VS Code workflow.

## 7. Coordinate the three sub-teams

| Sub-team | Own the first draft of | Agree before integrating |
| --- | --- | --- |
| Java domain model programmers | Entities, controlled service operations, statuses and business rules. | Method inputs/outputs, authorization, audit and transaction boundaries with SQL; callable behavior with GUI. |
| SQL specialists | Schema changes, queries, sample data, JDBC contract and local database setup notes. | Keys, owner isolation, amount fields and atomic writes with Java; columns shown by GUI. |
| GUI developers | Swing forms, workflow messages, handlers and refresh. | Required service calls, validation outcomes and data shown by the form. |

At a handoff, write down a concrete example and interface. For a preparation start, specify an order ID, acting employee, requested cartons and the exact success or rejection result. The SQL contributor confirms the relevant rows and transaction, Java provides the service operation, and GUI calls it and shows the returned state. Anyone may contribute across sub-teams. Ask for review from the area affected by your PR.

## 8. Troubleshoot without losing work

| Symptom | First check |
| --- | --- |
| `git` is unavailable | Install Git for the current OS, restart VS Code and check `git --version`. |
| Commit asks for an author identity | Configure `user.name` and `user.email` in the terminal as shown above, then retry. |
| Push denied | Confirm GitHub account, repository access and branch. Ask a maintainer for access or an agreed fork workflow. |
| `javac` reports the wrong version or cannot be found | Install JDK 17, reopen the terminal and set VS Code's Java runtime to 17. Check both `java -version` and `javac -version`. |
| VS Code runs the wrong class | Open the repository root, not just `src/`; use `src/app/Main.java` for the I1 demo and confirm `app.Main`. |
| Workbench connects but Java does not | Confirm that this increment actually implements JDBC, the local server is running, the JDBC driver is on the classpath, and the local connection settings match. |
| Agent edited unrelated files | Stop the session, inspect **Source Control** diffs and retain only reviewed changes. Ask for a narrower follow-up. Checkpoints may help with editor changes; Git still protects committed work. |
| Merge conflict | Open the conflict editor, ask the other contributor about the intended rule, resolve each affected file, then compile and demonstrate the affected workflow before completing the merge. |

## First contribution checklist

- [ ] Git, JDK 17, VS Code Java support and Copilot are working; Codex is optional.
- [ ] The cloned repository opens at its root and the current application runs.
- [ ] Local MySQL is ready when the selected task requires database work.
- [ ] The story, work package, dependencies and applicable decisions were read.
- [ ] The agent planned without edits, then implemented only the agreed slice.
- [ ] The diff was reviewed, compilation and relevant manual cases were reported honestly.
- [ ] Only intended files were staged, committed on a feature branch and shared in a PR.

## Official setup references

- [VS Code installation](https://code.visualstudio.com/download), [Java tutorial](https://code.visualstudio.com/docs/java/java-tutorial) and [Source Control quickstart](https://code.visualstudio.com/docs/sourcecontrol/quickstart)
- [Git downloads](https://git-scm.com/downloads) and [GitHub Copilot Student setup](https://docs.github.com/en/copilot/how-tos/copilot-on-github/set-up-copilot/enable-copilot/set-up-for-students)
- [GitHub in VS Code](https://code.visualstudio.com/docs/sourcecontrol/github) and [Copilot setup](https://code.visualstudio.com/docs/copilot/setup)
- [Codex IDE extension](https://developers.openai.com/codex/ide)
- [Temurin JDK 17](https://adoptium.net/temurin/releases/?version=17), [MySQL Community Server](https://dev.mysql.com/downloads/mysql/), [Workbench](https://dev.mysql.com/downloads/workbench/) and [Connector/J](https://dev.mysql.com/downloads/connector/j/)
