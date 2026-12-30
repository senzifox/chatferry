# ChatFerry

Carries chat between a Minecraft server and a Telegram group, both ways  

English | [Русский](README.ru.md)

> The mod is in alpha, config and behavior may change between versions without migration

## Features
- **Both ways** - server chat goes to the Telegram group, group messages go to the server chat
- **Joins and leaves** - Telegram sees who joined and who left
- **Server state** - a message when the server starts and when it stops
- **Who's online** - `/list` or `/online` in the group shows the players
- **Player heads** - a head from the player's skin before the name, off by default
- **Topics** - works with a whole group or with a single forum topic
- **Batching** - lines sent within 1.5 seconds go out as one message, so a busy chat fits into Telegram limits
- **Outages** - while Telegram is unreachable up to 500 lines wait in a queue, the server never freezes because of it
- **Your own Bot API server** - set its address if `api.telegram.org` is blocked or unstable
- **Changes on the fly** - `/chatferry` turns the bridge on and off and changes any setting without a restart
- **Languages** - English and Russian built in

In Telegram
```
✅ Server started
→ Steve joined the server
Steve: who took my dog
```
In Minecraft
```
[TG] Alex: he left on his own
```

Text only for now: deaths, advancements, replies, photos and stickers are not relayed

## Setup
1. Create a separate bot in [@BotFather](https://t.me/BotFather) and copy its token
2. Turn off privacy mode for the bot with `/setprivacy` in @BotFather, otherwise it sees only commands
3. Add the bot to the group. If it was already there, remove it and add it again
4. Send any message to the group, or to the topic you need
5. Open `https://api.telegram.org/bot<token>/getUpdates` in a browser
6. Copy `chat.id` from the response, with the minus sign. For a topic copy `message_thread_id` too
7. Put the token into the `CHATFERRY_TOKEN` environment variable of the server
8. Put the mod and [Fabric API](https://modrinth.com/mod/fabric-api) into `mods`
9. Start the server, the mod creates `config/chatferry.json` and stays off
10. Run `/chatferry set chatId <id>` in the server console, and `/chatferry set topicId <id>` for a topic
11. Run `/chatferry`, it shows `connected as @your_bot`

<details>
<summary>Command</summary>

For the console and operators with permission level 4, the default level for `/op`

| command | what it does |
|-|-|
| `/chatferry` | shows whether the bridge is connected and all settings |
| `/chatferry set <field> <value>` | changes a setting and saves it to `config/chatferry.json` |
| `/chatferry reload` | reads `config/chatferry.json` again after you edit it by hand |

- Fields are the keys from "Config" below, for example `/chatferry set events.chat false`
- `/chatferry set enabled false` turns the bridge off, `true` turns it on
- `bot.apiUrl`, `user.apiUrl` and both `tokenEnvironmentVariable` fields decide where the token goes, so only the server console can change them. Operators and RCON get a refusal
- A wrong value is not applied: the command names the reason and the bridge keeps working as before
- Before a switch to another account the mod checks that the account answers

</details>
<details>
<summary>Config</summary>

`config/chatferry.json` on the server, read at startup and by `/chatferry reload`. A missing key takes its default value, an unknown key is an error

| key | default | what it does |
|-|-|-|
| `enabled` | `true` | whether the bridge is on |
| `accountType` | `bot` | `bot` or `user`, see "Regular account" below |
| `bot.apiUrl` | `https://api.telegram.org` | Bot API server address for the bot |
| `bot.tokenEnvironmentVariable` | `CHATFERRY_TOKEN` | name of the environment variable with the bot token |
| `user.apiUrl` | empty | TDLight Bot API server address for the regular account |
| `user.tokenEnvironmentVariable` | `CHATFERRY_USER_TOKEN` | name of the environment variable with the regular account token |
| `chatId` | `0` | group id, required |
| `topicId` | `0` | forum topic id, `0` means the whole group |
| `language` | `en_us` | language of the messages in Telegram, `en_us` or `ru_ru` |
| `rateLimitPerMinute` | `20` | messages per minute to Telegram, a group accepts no more than 20 from a bot |
| `playerHeads.enabled` | `false` | player heads before names, see "Player heads" below |
| `playerHeads.ownerId` | `0` | id of the Telegram user who will own the emoji set with heads |
| `events.chat` | `true` | server chat |
| `events.joinLeave` | `true` | joins and leaves |
| `events.serverState` | `true` | server start and stop |

A dot means nesting: `events.chat` is the `chat` key inside `events`

Tokens are never stored in the config. A new or changed environment variable is seen only after a server restart

</details>
<details>
<summary>Player heads</summary>

The bot draws a head from the player's skin and adds it to its own custom emoji set. This works only if the owner of the bot has Telegram Premium, everybody in the group sees the heads

1. Open the bot in Telegram and press Start
2. Open `https://api.telegram.org/bot<token>/getUpdates` in a browser while the bridge is off
3. Copy `from.id` from the response
4. Run `/chatferry set playerHeads.ownerId <id>`
5. Run `/chatferry set playerHeads.enabled true`

- The first line of a new player goes without a head: it takes a few seconds to create
- After a skin change the mod creates a new head
- Players without a skin get Steve's head
- Anyone who has the link can open the emoji set, so warn your players
- Heads don't work with `accountType: user`
- Emoji ids are stored in `config/chatferry-heads.json`. If you delete the set in Telegram, the mod creates the heads again
- If Telegram refuses a head, `/chatferry` shows the reason. Fix it and run `/chatferry reload`, the mod will try again

</details>
<details>
<summary>Your own Bot API server</summary>

Any server compatible with the Bot API works, like [telegram-bot-api](https://github.com/tdlib/telegram-bot-api)

1. Get `chatId` as described in "Setup"
2. Open `https://api.telegram.org/bot<token>/logOut` once, otherwise the bot may miss messages
3. Run `/chatferry set bot.apiUrl <address>` in the server console

After `logOut` the bot can return to `api.telegram.org` only in 10 minutes

</details>
<details>
<summary>Regular account</summary>

`accountType: user` sends messages from a regular Telegram account instead of a bot. It needs [TDLight Bot API](https://github.com/tdlight-team/tdlight-telegram-bot-api) with user mode turned on, `api.telegram.org` accepts only bots

- Telegram may ban accounts that log in through unofficial clients, so use a bot unless you really can't
- Take a separate account: what you write from it by hand never reaches Minecraft
- Log in with [requests to the TDLight server](https://github.com/tdlight-team/tdlight-telegram-bot-api#user-mode), the mod never sees the phone number, the code or the password
- The token gives full access to the account, don't expose the TDLight port to the internet
- Keep the group in the main chat list, not in the archive

To switch between the bot and the regular account on the fly
1. Put the regular account token into the `CHATFERRY_USER_TOKEN` environment variable
2. Restart the server
3. Run `/chatferry set user.apiUrl <address>` in the server console
4. Run `/chatferry set accountType user`, and `bot` to go back

</details>
<details>
<summary>Good to know</summary>

- The bot has to be separate: two programs can't receive messages with the same token
- Messages written in Telegram while the server is off don't reach Minecraft
- Messages from other bots are ignored
- When you change the account, the group, the topic, the language, the rate limit or player heads, the bridge reconnects: queued lines get 3 seconds to go out the old way, the rest are lost and the log says how many
- When the queue is full the oldest lines are dropped, the log says how many
- If the bridge is silent, run `/chatferry` or look for `ChatFerry` in the server log, they name the reason

</details>

## Requirements

| minecraft | fabric loader | fabric api | java |
|-|-|-|-|
| 26.4 | 0.20.1+ | 0.169.3+ | 25+ |

The mod and [Fabric API](https://modrinth.com/mod/fabric-api) are needed on the server only, clients need nothing  
Build with `./gradlew build`, jar in `build/libs/`

## Feedback
For bugs, ideas or any other questions, [open an issue](https://github.com/senzifox/chatferry/issues) or [dm me](https://senzi.dev)

Copyright (c) 2026 senzifox, [GPL-3.0](LICENSE)
