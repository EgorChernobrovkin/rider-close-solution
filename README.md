# rider-close-solution

A Rider plugin that adds two tools to Rider's built-in MCP server:

- `list_open_solutions` lists the open solutions and their solution files.
- `close_solution` closes the solutions at or under a path (a `.sln`/`.slnx` file or a folder). Other solutions stay open. `dryRun: true` only reports what would close.

Rider's MCP server picks a project for every tool call, and the call fails when it cannot. Pass `rootFolder`: the folder of any open solution.

## Build

Needs JDK 25 and a local Rider 2026.3 install.

```
./gradlew buildPlugin -PriderPath=/opt/rider
```

The plugin is `build/distributions/rider-close-solution-<version>.zip`.

## Install

Unzip it into Rider's plugins directory and restart Rider. For a headless Rider on Linux (`remote-dev-server.sh`), that directory is `~/.local/share/JetBrains/Rider2026.3`.
