# DeluxeMenusCommandPreview

**Join the SQWARE Discord: [discord.sqware.gg](https://discord.sqware.gg).**

DeluxeMenusCommandPreview registers lightweight bridge commands so DeluxeMenus menu aliases show as valid commands while players type.

Minecraft's command preview only knows about commands in the server command tree. DeluxeMenus `open_command` aliases can work after pressing Enter while still showing as red/invalid while typing. This plugin registers the desired labels as real Bukkit commands and forwards them to DeluxeMenus.

Use it when you want DeluxeMenus aliases such as `/shop` or `/ranks` to appear as valid commands in modern Minecraft clients.

## Features

- Registers configured menu aliases as real Bukkit commands.
- Forwards commands to DeluxeMenus directly or through a fallback command.
- Skips existing command labels by default to avoid taking over commands owned by another plugin.
- Supports aliases, descriptions, usage strings, permissions, and player-only command gates.
- Reload and status commands for admins.

## Requirements

- Paper `26.2+`
- Java `25+`
- DeluxeMenus
- Maven wrapper included

## Default Commands

The bundled config registers:

```text
/shop
/shops
/economyshop
```

All three open the DeluxeMenus menu named `shop`.

## Configuration

Add more commands under `commands`:

```yaml
commands:
  ranks:
    enabled: true
    command: "ranks"
    aliases:
      - "rank"
    description: "Open the ranks menu."
    usage: "/ranks"
    permission: ""
    player-only: true
    menu: "ranks"
    open-via-deluxemenus-api: true
    fallback:
      enabled: true
      as: "console"
      command: "dm open <menu> <player>"
```

By default, `settings.skip-existing-commands: true` prevents this plugin from taking over labels already owned by another plugin. If a label is already owned, it is skipped and logged.

## Commands

```text
/menupreviewbridge status
/menupreviewbridge reload
```

Aliases: `/mpb`, `/commandpreviewbridge`

## Permissions

```text
deluxemenuscommandpreview.admin  - status and reload commands, default op
```

## Build

```powershell
.\mvnw.cmd package
```

The jar is written to `target/DeluxeMenusCommandPreview-0.1.0.jar`.

## Notes

There is no client-side-only way to make a command preview as valid. The command must be registered server-side. This plugin keeps the command behavior as a bridge by forwarding to DeluxeMenus directly or through the configured fallback command.

Commands added or changed while players are online may require a relog if the server does not expose command-tree syncing.

## License

DeluxeMenusCommandPreview is licensed under the Apache License, Version 2.0.
