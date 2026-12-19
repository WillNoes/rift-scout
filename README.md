# TeamManager

A scouting tool for your League of Legends team:

- **Champion pools.** It pulls every tracked player's Ranked Solo/Duo and Flex games from the Riot API and shows the champions they play, with games, win rate, KDA and CS/min. Scrims you enter count too. You can filter by Solo/Duo, Flex and Scrims.
- **Pick & ban stats.** Enter the drafts from your scrims and from opponents' games you've scouted. For any team, it shows what they pick (overall, first pick and per role), what they ban, what gets banned against them, their blue/red side record, and their most contested champions.
- **Series and fearless draft.** When adding a draft, choose Best of 3, Best of 5, 3 games or 5 games and whether it's fearless. Add the next game with **Add game N** on the Drafts page. In a fearless series, champions picked by either team in earlier games are locked: the picker shows which game took them, and the backend refuses illegal picks (bans are still free). Series end by themselves once someone wins the Bo, or when all fixed games are played.
- **Fearless planner.** A team tab showing each player's champion pool in role order, with champions already used in the series crossed out, so you can see what everyone has left for the next game. It also works on opponents whose players you track.
- **Stats per game number.** The pick & ban stats can be filtered to game 1, 2, 3 … of series, to see what a team prioritises while everything is still open.
- **Scrims against random teams.** Set a side to *Enemy (not tracked)*, with an optional name, when you don't want to create a team for the opponent. The draft still counts for your team's stats.
- **Opponent scouting.** Add an enemy team's Riot IDs to see their solo queue champion pools next to their draft history.

Backend: Spring Boot 3.5 (Java 21) with an H2 file database. Frontend: React + Vite + TypeScript.

## Why the Riot API and not op.gg

op.gg has no public API, and scraping it breaks whenever they change their site. op.gg gets its data from the **Riot API**, so this app goes straight to the source.

**Scrims can't be pulled automatically.** Scrims are custom games, and the Riot API doesn't return custom-game data (only games created with tournament codes, which need an approved production key). That's why drafts get typed in on the **Add draft** page. It takes about a minute per game.

## First run

You need Java 21, Maven and Node 20+.

### 1. Get a Riot API key

1. Sign in at <https://developer.riotgames.com> with your Riot account.
2. Copy the **Development API Key** from the dashboard. It expires every 24 hours.
3. For something you'll keep using, choose **Register Product → Personal API Key**. Describe it as a private stats tool for your team. Personal keys don't expire daily.

You can paste the key on the app's **Settings** page, or start the backend with the environment variable `RIOT_API_KEY=RGAPI-...`. Never commit a key to Git.

### 2. Start the backend

```bash
cd backend
mvn spring-boot:run
```

You can also open `backend/` in IntelliJ and run `RiftScoutApplication`. The API runs on <http://localhost:8090>.

On the first start, the app creates **"Our team"** with bubbles#ppgeu, noerring#euw, prey#rat, risskovdreng#8240 and aSenseless#EUW (see `config/DataSeeder.java`). Rename it with the **Rename** button next to the team name, and set everyone's role on the team's **Players** tab.

### 3. Start the frontend (development)

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. The dev server forwards `/api` to the backend.

### 4. Sync

Click **Sync team** or **Sync all players**. The sync pulls **every Ranked Solo/Duo and Flex game since 1 January this year** (about when the season starts). Listing the games is cheap, but each game's details is one request, and a development or personal key allows 100 requests per 2 minutes. That's about 50 games a minute, so the first sync of 5 active Master players with a few hundred games each can take 30–60 minutes. It runs in the background, saves as it goes (stopping halfway keeps what's done), and the sidebar shows which player and game it's on. Later syncs only fetch new games and finish in seconds. The backend also syncs every player automatically every 3 hours.

## Running it as one app (e.g. on a server)

```bash
cd frontend && npm install && npm run build     # builds into backend/src/main/resources/static
cd ../backend && mvn package
RIOT_API_KEY=RGAPI-... TEAM_PASSWORD=choose-something java -jar target/rift-scout-0.1.0.jar
```

Everything is then served on port 8090. **Set `TEAM_PASSWORD` before putting the app on the internet.** With it set, the browser asks for the password (any username works). Put HTTPS in front of it (Caddy or nginx) so the password isn't sent in plain text.

The database is the file `backend/data/riftscout.mv.db`. Back up that file to back up everything. For Postgres, see the commented lines in `application.properties`.

## Importing drafts from a file

Typing every pick and ban is slow, so `scripts/import-drafts.mjs` adds the games of a series from a small JSON file (see `scripts/drafts/` for an example and the top of the script for the format):

```bash
node scripts/import-drafts.mjs scripts/drafts/2026-12-ragnarok-vs-e4ul.json --dry-run   # check first
node scripts/import-drafts.mjs scripts/drafts/2026-12-ragnarok-vs-e4ul.json             # save
```

With `"firstGame": "latest"`, your team's most recently saved draft becomes game 1 (it's turned into a series if it isn't one yet). Your picks are linked to your players by role. Running it twice doesn't duplicate anything.

## Configuration

`backend/src/main/resources/application.properties`:

| Property | Default | What it does |
|---|---|---|
| `riot.platform` / `riot.region` | `euw1` / `europe` | Server routing. EUNE: `eun1` / `europe`. |
| `riot.history-since` | blank (1 Jan this year) | Pull ranked games from this date, e.g. `2026-06-01`. `all` = everything Riot still keeps (about 2 years) |
| `riot.max-matches-per-queue` | 1000 | Safety cap on games per queue per player |
| `riot.auto-sync-enabled`, `riot.auto-sync-cron` | on, every 3 h | Background sync |
| `riot.requests-per-second`, `riot.requests-per-two-minutes` | 20, 100 | Rate limits; raise these if Riot gives you a bigger key |
| `app.team-password` | empty | Password for the whole app |

## How the stats are calculated

- **KDA** is (kills + assists) / deaths, summed over all games (deaths of 0 count as 1), like op.gg.
- **Remakes** (early surrenders) are skipped.
- **Scrim games** count for a player when that player is selected on the pick in the draft (the editor fills this in from roles). K/D/A and CS are optional. Scrims without them still count toward games and win rate, and CS/min also needs the game length.
- **Presence** means the share of a team's drafts where a champion was picked by them, banned by them or banned against them.
- **First pick** means the team's B1 or R1.
- Win rates on fewer than 3 games are never highlighted.

## Project layout

```
backend/src/main/java/dk/willnoes/riftscout/
  model/     Role, Side, GameSource, DraftType
  stats/     Pure-Java stat calculators (no Spring; easy to unit test)
  domain/    JPA entities: Team, Player, PlayerMatch, Draft, DraftPick, DraftBan, AppSetting
  repo/      Spring Data repositories
  riot/      Riot API client with rate limiter and retry on 429/5xx
  service/   TeamService, DraftService, StatsService, SyncService, SettingsService
  web/       REST controllers + JSON DTOs
  config/    Properties, optional team password, first-run seed data
frontend/src/
  pages/       Team (pools, pick & ban stats, drafts, players), Player, Drafts, Draft editor, Settings
  components/  Champion picker, draft card, roster card, win-rate bar, sync status
```

### REST API

| | |
|---|---|
| `GET /api/teams`, `POST /api/teams`, `PUT/DELETE /api/teams/{id}` | Teams |
| `POST /api/teams/{id}/players`, `PUT/DELETE /api/players/{id}` | Players (body: `{"riotId":"prey#rat","role":"MID"}`) |
| `GET /api/teams/{id}/overview?sources=SOLO,FLEX,SCRIM` | Roster with top champions |
| `GET /api/teams/{id}/draft-stats?type=SCRIM&last=10&game=1` | Pick/ban stats |
| `GET /api/players/{id}/champions?sources=SOLO` | One player's champion stats and recent games |
| `GET/POST /api/drafts`, `GET/PUT/DELETE /api/drafts/{id}` | Drafts (POST with `newSeries` or `seriesId` for series games) |
| `GET /api/series/{id}` | A series with its games, whether it's finished, and the next game number |
| `POST /api/sync`, `/api/sync/teams/{id}`, `/api/sync/players/{id}`, `GET /api/sync/status` | Syncing |
| `GET /api/settings`, `PUT /api/settings/riot-key` | API key |

Champion names and icons come from Riot's public Data Dragon CDN, loaded by the browser.

## Ideas for later

- Head-to-head view: your record and drafts against one specific opponent
- Draft-phase order (B1 R1 R2 B2 B3 …) instead of order within each side
- Import a scrim from a tournament code, if you get a production key
- Champion mastery (champion-mastery-v4) on player pages

---

TeamManager isn't endorsed by Riot Games and doesn't reflect the views or opinions of Riot Games or anyone officially involved in producing or managing Riot Games properties. Riot Games and all associated properties are trademarks or registered trademarks of Riot Games, Inc.
