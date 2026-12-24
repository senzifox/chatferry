# ChatFerry

Carries chat between a Minecraft server and a Telegram group, both ways  

English | [Русский](README.ru.md)

> The mod is in alpha, config and behavior may change between versions without migration

## Features
- **Both ways** - server chat goes to the Telegram group, group messages go to the server chat
- **Joins and leaves** - Telegram sees who joined and who left
- **Server state** - a message when the server starts and when it stops
- **Who's online** - `/list` or `/online` in the group shows the players
- **Topics** - works with a whole group or with a single forum topic
- **Batching** - lines sent within 1.5 seconds go out as one message, so a busy chat fits into Telegram limits
- **Outages** - while Telegram is unreachable up to 500 lines wait in a queue, the server never freezes because of it
- **Your own Bot API server** - set its address if `api.telegram.org` is blocked or unstable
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
10. Set `chatId` in the config, and `topicId` for a topic
11. Restart the server, the log shows `Connected to Telegram as @your_bot`

<details>
<summary>Config</summary>

`config/chatferry.json` on the server, read once at startup. A missing key takes its default value

| key | default | what it does |
|-|-|-|
| `apiUrl` | `https://api.telegram.org` | Bot API server address |
| `accountType` | `bot` | `bot` or `user`, see "Regular account" below |
| `tokenEnvironmentVariable` | `CHATFERRY_TOKEN` | name of the environment variable with the token |
| `chatId` | `0` | group id, required |
| `topicId` | `0` | forum topic id, `0` means the whole group |
| `language` | `en_us` | language of the messages in Telegram, `en_us` or `ru_ru` |
| `rateLimitPerMinute` | `20` | messages per minute to Telegram, a group accepts no more than 20 from a bot |
| `events.chat` | `true` | server chat |
| `events.joinLeave` | `true` | joins and leaves |
| `events.serverState` | `true` | server start and stop |

The token is never stored in the config

</details>
<details>
<summary>Your own Bot API server</summary>

Any server compatible with the Bot API works, like [telegram-bot-api](https://github.com/tdlib/telegram-bot-api)

1. Get `chatId` as described in "Setup"
2. Open `https://api.telegram.org/bot<token>/logOut` once, otherwise the bot may miss messages
3. Set the server address in `apiUrl`
4. Restart the Minecraft server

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

</details>
<details>
<summary>Good to know</summary>

- The bot has to be separate: two programs can't receive messages with the same token
- Messages written in Telegram while the server is off don't reach Minecraft
- Messages from other bots are ignored
- When the queue is full the oldest lines are dropped, the log says how many
- If the bridge is silent, look for `ChatFerry` in the server log, it names the reason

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
