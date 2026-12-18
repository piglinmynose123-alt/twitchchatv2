# Twitch Ghost Chat

Client-side Fabric mod (Minecraft 1.21.11). Every message in your Twitch chat appears as
floating ghost text near you: it drifts up, wobbles, then fades away. Only you see it
(works in singleplayer and on any server). No Twitch login needed - it reads chat anonymously.

## Commands
- `/ghostchat join <channel>`  connect (saved, auto-connects next launch)
- `/ghostchat leave`
- `/ghostchat test <text>`     spawn a test ghost
- `/ghostchat clear`
- `/ghostchat lifetime <sec>`
- `/ghostchat scale <x>`

Config: `.minecraft/config/twitchghosts.json`

## Build
Push to GitHub -> Actions tab -> "build" -> download the `twitch-ghost-chat` artifact.
Put the jar (plus Fabric API) in your mods folder.
