# BattlePass

A configurable Minecraft battle pass plugin for Paper/Spigot servers. Server admins drop the JAR in their `plugins/` folder, edit the YAML configs, and players get tiers, rewards, daily/weekly/season challenges, and an in-game GUI.

## Features

- **Seasons** — define start/end timestamps; admins can reset progress when a season rolls over.
- **Tiers** — configure any number of tiers and the XP needed to advance. Each tier has free and premium reward tracks.
- **Premium track** — granted by permission node (`battlepass.premium`) or per-player via `/bpadmin grantpremium`.
- **Challenges** — daily, weekly, or season-long objectives that grant battle pass XP. Built-in objective types: kill mobs, break/place blocks, fish, craft items, play time.
- **In-game GUI** — chest-menu UI showing tier progress and a separate menu for challenges with progress bars. Fully customizable through GUI templates (see [GUI templates](#gui-templates)).
- **SQLite storage** — zero-setup; player progress and reward claims persist across restarts.
- **Vault integration** — when [Vault](https://www.spigotmc.org/resources/vault.34315/) and an economy plugin are installed, players can buy the premium pass with `/bp buypremium` (price configurable in `config.yml`).
- **PlaceholderAPI integration** — when [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) is installed, the plugin registers `%battlepass_*%` placeholders for use in scoreboards, chat, etc.

## Build

Requires JDK 17+ and Maven.

```bash
mvn package
```

The shaded plugin JAR lands in `target/battlepass-<version>.jar`. Drop it into your server's `plugins/` directory.

## Commands

### Players (`battlepass.use` — default true)

| Command | What it does |
| --- | --- |
| `/bp` or `/bp open` | Open the battle pass GUI |
| `/bp challenges` | Open the challenges GUI |
| `/bp claim <tier> [free\|premium]` | Claim a reward |
| `/bp info` | Show your XP, tier, and premium status |
| `/bp buypremium` | Buy the premium pass with in-game currency (requires Vault) |

### Admins (`battlepass.admin` — default OP)

| Command | What it does |
| --- | --- |
| `/bpadmin reload` | Reload `config.yml`, `pass.yml`, `challenges.yml`, and the active GUI template |
| `/bpadmin addxp <player> <amount>` | Add XP to a player |
| `/bpadmin setxp <player> <amount>` | Set a player's XP |
| `/bpadmin grantpremium <player>` | Grant the premium track |
| `/bpadmin revokepremium <player>` | Revoke the premium track |
| `/bpadmin info <player>` | Show a player's progress |
| `/bpadmin resetseason` | Wipe all progress for the current season |

## Configuration

### `config.yml`

Storage settings, default per-minute XP, premium permission node, and message templates.

### `pass.yml`

Defines the active season and tier rewards. Rewards are lists of console commands; `%player%` is replaced with the player's name.

```yaml
season:
  id: season-1
  name: "&6Season 1"
  start: "2026-04-01T00:00:00Z"
  end:   "2026-07-01T00:00:00Z"

xp-per-tier: 1000

tiers:
  '1':
    free:    ["give %player% diamond 1"]
    premium: ["give %player% emerald 2"]
  '5':
    free:    ["give %player% experience_bottle 8"]
    premium: ["give %player% elytra 1"]
```

### `challenges.yml`

Defines challenges. Each challenge has a `period` (`DAILY`, `WEEKLY`, `SEASON`), an `objective`, and an XP reward.

```yaml
challenges:
  daily-zombie-hunter:
    name: "&aZombie Hunter"
    description: "Kill 10 zombies"
    period: DAILY
    objective:
      type: KILL_ENTITY
      target: ZOMBIE
      amount: 10
    xp: 100
```

Supported `objective.type` values: `KILL_ENTITY`, `BREAK_BLOCK`, `PLACE_BLOCK`, `FISH_CAUGHT`, `CRAFT_ITEM`, `PLAY_TIME_MINUTES`. Use `target: ANY` to match any entity/material.

## GUI templates

Pick which look the battle pass GUI uses in `gui.yml`:

```yaml
template: classic   # or: train
```

Two templates ship in `templates/`:

- **classic** — six-row chest with tier indicators, free track, and premium track laid out in horizontal rows. The familiar battle-pass look.
- **train** — a minecart that travels along a rail. Each tier is a station; powered rails sit behind the player's current tier, plain rails sit ahead, and the minecart marks where the player is right now. Reward chests sit above and below the rail.

Templates are plain YAML — open the chosen file in `templates/` to change inventory size, slot layouts, materials, names, lore, custom model data, and glow flags. To add your own template, drop a new YAML file into `templates/` and point `template:` at its filename (without `.yml`).

Each item template exposes:

| Field | Purpose |
| --- | --- |
| `material` | Bukkit material name |
| `name` | Display name (`&` color codes supported) |
| `lore` | List of lore lines (`&` color codes supported) |
| `custom-model-data` | Integer for resource-pack icons |
| `glow` | `true`/`false` to add an enchant glint |

A lore line that is exactly `{rewards}` is expanded into one line per reward command for that tier.

Tier indicators support state-aware icons: `completed`, `current`, `upcoming` (used by the train template), with a fallback to `unlocked`/`locked` (used by the classic template). Reward icons support: `available`, `claimed`, `locked`, `premium-locked`, `empty`.

## Permissions

| Node | Default | Purpose |
| --- | --- | --- |
| `battlepass.use` | true | Use the battle pass and open the GUI |
| `battlepass.premium` | false | Unlocks the premium reward track |
| `battlepass.admin` | op | Admin commands and `/bpadmin` |

## Optional integrations

The plugin **soft-depends** on Vault and PlaceholderAPI: if either is missing, the plugin still loads and the rest of the features keep working — only the relevant integration is skipped.

### Vault (premium pass purchases)

With Vault and an economy plugin (EssentialsX, CMI, etc.) installed, players can buy the premium pass:

```yaml
premium:
  purchase:
    enabled: true
    price: 1000.0
```

`/bp buypremium` checks the configured price, withdraws it via Vault, and grants the premium track on success.

### PlaceholderAPI

The plugin registers an expansion with the identifier `battlepass`. Available placeholders:

| Placeholder | Description |
| --- | --- |
| `%battlepass_tier%` | Player's current tier number |
| `%battlepass_max_tier%` | Highest tier configured |
| `%battlepass_xp%` | Total XP this season |
| `%battlepass_xp_into_tier%` | XP earned into the current tier |
| `%battlepass_xp_to_next%` | XP remaining to the next tier |
| `%battlepass_xp_per_tier%` | XP needed per tier |
| `%battlepass_premium%` | `true` / `false` |
| `%battlepass_claimed_free%` | Number of free rewards claimed |
| `%battlepass_claimed_premium%` | Number of premium rewards claimed |
| `%battlepass_active_challenges%` | How many challenges the player has loaded |
| `%battlepass_season_id%` | Active season id |
| `%battlepass_season_name%` | Active season display name |
| `%battlepass_season_active%` | `true` if the season is currently active |

## Storage

Uses SQLite (`battlepass.db` in the plugin's data folder by default). Tables:

- `player_progress(uuid, season_id, xp, premium)`
- `claimed_rewards(uuid, season_id, tier, track)`
- `challenge_progress(uuid, challenge_id, period_start, progress, completed, claimed)`

Daily challenges use UTC midnight as their period boundary; weekly challenges use UTC Monday.

## Layout

```
src/main/
├── java/com/battlepass/
│   ├── BattlePassPlugin.java   # plugin entrypoint
│   ├── command/                # /bp and /bpadmin
│   ├── config/                 # YAML loaders (incl. GuiConfig)
│   ├── gui/                    # template-driven chest-menu UIs
│   ├── integration/            # Vault and PlaceholderAPI hooks
│   ├── listener/               # join/quit + objective tracking
│   ├── model/                  # data classes
│   ├── service/                # business logic
│   ├── storage/                # SQLite + DAOs
│   └── util/
└── resources/
    ├── plugin.yml
    ├── config.yml
    ├── pass.yml
    ├── challenges.yml
    ├── gui.yml                 # picks the active template
    └── templates/              # bundled GUI templates
        ├── classic.yml
        └── train.yml
```
