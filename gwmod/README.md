# Youcef's Giveaways (Fabric, client-side, Minecraft 26.3)
Giveaways with 12 minigames. Viewers type `!join TheirUsername` in your Twitch or YouTube chat.

## Get the .jar (no installs): GitHub Actions
1. Edit gradle.properties: copy the loom / fabric-api / loader versions from https://fabricmc.net/develop (Minecraft 26.3).
2. Create a GitHub repo, upload this whole folder (including the hidden .github folder), open Actions -> build -> download `gwmod-jar`.
Or build locally (Java 25 + Gradle): `gradle build` -> build/libs/youcefs-giveaways-1.0.0.jar
Put the jar + Fabric API in your mods folder.

## Using it (press G)
MAIN MENU
- Go live: Twitch / YouTube buttons turn your chat tracking ON or OFF. (TikTok is greyed out: not supported yet.)
- Chat links: second menu where you paste your Twitch link/name and YouTube live link + API key. Saved for next time.
- Prize, Entry time and Minigame time sliders.
- Minigame button: opens the picker (Random or any of the 12 games; hover for what each does).
- Options: max entrants, auto-draw, panel position, show last winner.
- START GIVEAWAY / Draw now.
H = draw a winner right now. Rebind both keys in Options > Controls > Youcef's Giveaways.

## YouTube setup (one time, free)
YouTube needs an API key so the mod can read your live chat:
1. Go to console.cloud.google.com, create a project.
2. APIs & Services > Library > search "YouTube Data API v3" > Enable.
3. APIs & Services > Credentials > Create credentials > API key. Copy it.
4. In the mod: G > Chat links > paste the key and the link of your LIVE stream. Save.
The stream must already be live. A new stream means a new link. The key is saved as plain text in
config/youcefs-giveaways.properties, so don't share that file. The free daily quota covers a few hours of chat reading.

Games: horse coinflip dice rps guess slots highcard hotpotato royale wheel highlow reaction
