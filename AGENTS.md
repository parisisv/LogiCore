# LogiCore agent instructions

## Language and team communication

- Respond in Greek when the user's prompt is in Greek, and in English when it is in English. Follow an explicit request for a conversational language. Retain technical and project management terms in English within Greek explanations.
- Write code and repository context files only in English. This includes identifiers, package names, comments, Javadoc, agent instructions, plans, decision logs, requirements documentation and commit messages. Use English for new application messages and UI labels. Preserve existing business data and names in their original language.
- Explain generated code and documentation in Greek in chat when requested. Do not duplicate the repository context files in Greek or translate existing files as a side effect of a Greek conversation.
- If asked why a file or code is in English, explain in the user's conversational language that the team uses English for consistent shared terminology and efficient reuse of context. Greek text can require more tokens than equivalent English text, but the ratio depends on the model, tokenizer and wording. Do not assert a fixed twofold increase or infer output token usage from the language of the prompt. Give numerical comparisons only when measured for equivalent texts with the relevant tokenizer.
- If the agent replies in English to a Greek prompt, correct the conversational language to Greek. The English requirement for repository content does not require English chat replies. Do not pressure teammates to switch languages.

## Start with the requested behavior

- LogiCore is a Java desktop capstone for a multi-client warehouse. Explain the business action and its observable outcome before proposing classes.
- During planning, make no edits. Identify the story, selected acceptance criteria, affected code, exclusions and verification cases. During implementation, change only the requested slice. A story reference alone does not authorize dependent stories.
- Read the relevant sections of `docs/requirements/LogiCore__Business_Process_Analysis_and_MVP_Requirements_v2.md` for approved behavior. Read `src/` for current behavior. Use `docs/increments/LogiCore_Increment_1.md` for historical demo scenarios. Its old package paths are obsolete.
- Consult `docs/architecture/LogiCore_ERD.md` and `database/LogiCore_Schema.sql` for data contracts when relevant. They describe the target MySQL design. Check whether persistence actually exists before relying on it.
- Identify conflicting rules with file names and story IDs. Ask for a decision if the conflict changes behavior. Label proposals and deferred criteria explicitly. Do not silently revise requirements to fit code.
- Consult the [development roadmap](docs/roadmap.md) before planning or implementing a feature. Identify the work package, delivery target, prerequisites and responsible sub-team. Read the active increment plan when one exists. Distinguish the full MVP, current increment and immediate task.
- Check the [decision log](docs/decisions.md) for relevant decisions. Follow `ACCEPTED` entries within their scope and flag `OPEN` decisions that affect the task. Cite the applicable decision and story IDs when reporting a conflict. Treat roadmap proposals as planning guidance until the team accepts them.

## Keep the design explainable

- Keep console input, demonstration data and display in `src/app/`. Put business validation, permissions and state changes in `src/domain/`. Keep JDBC and GUI code separate from domain logic.
- Preserve the plain Java project unless the task changes it. Do not introduce build tools, frameworks, dependencies, GUI or database changes as side effects. Prefer small methods and simple object collaboration.
- Preserve the original client request and saved delivery address. Client references are unique per client. An operational order has its own ID. Multiple portions can eventually share a request.
- Track inventory by client and SKU. Registration records full demand even on shortage and commits zero. Preparation must recheck current availability for all lines together. Never reserve from another client or deduct on-hand stock at preparation. Splitting requires explicit authorization under US-28.
- Check roles and US-24 audit obligations for each change. A rejected operation must leave business state unchanged. Do not log a successful change for a failed action.
- Do not edit generated classes, expose credentials, run schema scripts, or commit or push changes unless specifically requested. Preserve unrelated work.

## Java OOP course boundaries

- Target OpenJDK 17, with the team's reference environment at version 17.0.21.1. Use English identifiers and named packages, never the default package. Do not use features requiring a newer Java release or preview features.
- Restrict solutions to the course topics described below. Use Java features outside this coverage or external libraries only when strictly necessary for the requested behavior, and explain why. Preserve existing working Java 17 constructs instead of rewriting them solely to match a preferred style.
- Model domain entities as cohesive classes with private fields, constructors and encapsulated methods. Separate Main entry points from domain models. Explain classes, references and object collaboration through the relevant warehouse workflow.
- Use explicit static types, standard control structures and Scanner for console input. Use static for class-level constants or helpers and the required main entry point. Keep mutable business state in objects.
- Connect objects through composition, references and method calls instead of direct field access. Use this to refer to the current object and distinguish fields from parameters where helpful. Choose unidirectional references unless navigation in both directions is needed. Maintain consistency when changing a bidirectional association.
- Prefer generic ArrayList<E> for variable-size collections over fixed arrays. Use arrays when capacity is fixed or an API requires them. Use collection interfaces such as List<E> where appropriate and preserve defensive copies or unmodifiable views that protect encapsulation.
- Use extends and super, abstract classes and implements interfaces when they serve a real design need. Honor the Liskov Substitution Principle. Do not force inheritance or create interfaces merely to demonstrate course concepts. Prefer composition where it expresses the relationship more clearly.

## Swing GUI and separation of responsibilities

- When GUI implementation is requested, use javax.swing and java.awt, including JFrame, standard layout managers and ActionListener handlers. Swing/AWT is the selected GUI technology. GUI functionality still requires inclusion in the requested increment or task.
- Have handlers collect input, call domain or application services and display results. Keep business rules, authorization and inventory calculations outside UI classes. Keep JDBC access separate from UI handlers and domain models.
- Create and update Swing components on the Event Dispatch Thread. Keep blocking database and file operations off that thread, using standard Java mechanisms when needed and explaining any unfamiliar construct.

## Persistence, lambdas and Git

- Use text or binary streams appropriate to the file format and manage owned resources with try-with-resources. Handle malformed input and I/O failures explicitly. Do not add file persistence merely because streams are a course topic.
- Use JDBC for the planned MySQL integration. Parameterize data values with PreparedStatement, manage Connection, PreparedStatement and ResultSet resources with try-with-resources, and use explicit commit/rollback boundaries for related writes. Keep application behavior consistent with schema constraints and the ERD.
- Use concise lambdas for functional interfaces when they improve clarity, including suitable event handlers. Avoid dense expressions that obscure business rules.
- Keep generated output such as .class files, bin/ and out/, credentials and personal IDE metadata out of Git. Preserve intentionally shared, portable settings such as the existing .vscode/settings.json. Do not remove tracked configuration without checking its purpose.
- Review the diff before reporting completion. Keep changes focused and explain one important design choice in language a Java student can defend.

## Testing & Exception Handling

* **Testing Scope:** Automated unit testing (e.g., JUnit) and test suites are **outside the scope** of the capstone project. Do not generate test classes, mock setups, or testing dependencies unless explicitly requested.
* **Pragmatic Exception Handling:** Keep error handling lightweight and proportional to the codebase. Use `try-catch` (and `try-with-resources` for I/O or JDBC) only where checked exceptions require it or where critical user/file/database failures must be prevented from crashing the application. Avoid defensive over-engineering, custom exception hierarchies, or exhaustive edge-case validation that inflates code size and obscures core OOP logic.

## Verify the change

From the repository root in PowerShell, with a JDK on PATH, use a fresh output directory or the following local output path. Stop if compilation fails.

```powershell
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
javac -d out $sources
if ($LASTEXITCODE -eq 0) { java -cp out app.Main }
```

- Keep compiled output out of source control. For registration changes run the five cases in `docs/increments/LogiCore_Increment_1.md` in one fresh session. Expected request/order/audit counts are 1/1/2, 1/1/2, 2/2/4, 2/2/4 and 3/3/6.
- For new behavior verify success, rejection and unchanged state after failure. Where relevant, verify repeat attempts and client isolation. A sequential console demo cannot establish multi-user transaction safety.
- Select relevant edge cases, including empty input, invalid quantities, duplicates, unauthorized actors, shortage and repeat operations. For persistence changes also check rollback and database integrity. Run checks only when authorized by the current task. If the user requests instructions or a draft only, provide verification instructions and clearly state what was not executed.
- Report changed files, acceptance criteria covered, commands actually run, observed results and unverified cases. Explain one important design choice in language a Java student can defend. Do not mark an entire story complete for a partial implementation.
