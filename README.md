
# UMFloodwatch

WIA2007 group project: users report drains, AI checks whether they are blocked, and the app shows a flood risk level.

## First-time setup

1. Accept the GitHub invite in your email.
2. In Android Studio: **File → New → Project from Version Control**, then paste this repository's link.
3. Wait for Gradle sync, then press **▶**. You should see four tabs: Home, Report, Map and Safety.
4. If it does not run, tell the group before changing anything.

## Who does what

| Member | Part | Main files (create them if missing) |
|---|---|---|
| Amirun | Home, Safety, navigation | `HomeFragment`, `SafetyFragment` and their layouts |
| Ammar,Aiman | AI model | `DrainClassifier.java`, model file in `assets` |
| Haziq | Camera and report | `ReportFragment`, `fragment_report.xml` |
| Hazim | Database | `Report.java`, `ReportRepository.java` |
| Aasim | Map | `MapFragment`, `fragment_map.xml` |
| Hakimi | Weather and risk | `WeatherService.java`, `RiskCalculator.java` |

Java files go in `app/src/main/java/my/edu/um/Umfloodwatch` (capital **U**).

## Every time you work

1. Switch to `main` and update: **Git → Update Project**.
2. Create your branch from `main` (branch menu at the top → **New Branch**), e.g. `feature/map`.
3. Make your changes and run the app.
4. **Commit** with a clear message, e.g. `Add map markers`, then **Push**.
5. On GitHub, open a **Pull Request** into `main`.
6. Ask one teammate to check it, then **Merge**.
7. Tell the group, so they can bring the changes into their branches.

To bring new `main` changes into your branch: commit your work, run **Git → Fetch**, open the branch menu, choose `origin/main`, then **Merge into current branch**.

After your pull request is merged, start your next task on a new branch from the updated `main`.

## Rules

- Do not commit directly to `main`.
- Never use **Force Push**.
- Stay in your own files where possible.
- Tell the group **before** editing a shared file: `AndroidManifest.xml`, `build.gradle.kts`, `libs.versions.toml`, `nav_graph.xml`, `strings.xml`, `themes.xml`, `MainActivity.java`.
- Only push code that builds and runs.
- Never commit `local.properties`, API keys, passwords or tokens.
- Commit from your own GitHub account. It is the evidence of your contribution.
- Do not update Android Studio project versions (Gradle or plugin) if prompted, without asking the group.

## If you get a conflict

Android Studio shows both versions. Keep the lines that are needed (often both), click **Apply**, run the app, then commit. If unsure, ask the person who wrote the other change. Do not just accept all of yours or theirs.

## AI usage

Record every AI tool you use: the prompt, what you used, and how you tested and changed it. The report needs this log.
