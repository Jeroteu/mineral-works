# How to turn this folder into a mod (no experience needed)

This folder is the mod's **source code**. A mod you can play is a single file ending in `.jar`.
Turning the folder into the `.jar` is called "building". You do it **once**. The easiest way is to let
GitHub build it for you, so you install nothing on your computer.

## What you need first (in the game)
Your Minecraft must be: **Minecraft 1.21.1 + NeoForge + Create 6.0.x**.
(Not Forge for older versions, not Fabric.) Install NeoForge for 1.21.1 and Create for 1.21.1 from
CurseForge or Modrinth, and make sure that profile starts and reaches the title screen.

---

## Way 1 (easiest): let GitHub build it. Nothing to install.

### Step 1: make a free GitHub account
1. Go to github.com and click **Sign up**. Make an account and confirm your e-mail.

### Step 2: make a new repository (a project folder online)
1. Click the **+** at the top right, then **New repository**.
2. Name it `mineral_works`. Leave everything else as it is. Click **Create repository**.

### Step 3: upload the files
1. Unzip `mineral_works.zip` on your computer.
2. Open the unzipped folder. You should see `build.gradle`, `gradle.properties`, `settings.gradle`, a `src` folder,
   a `.github` folder, and some other files.
   (If you can't see `.github`, turn on "show hidden files" in your file explorer.)
3. On your new repository page click **uploading an existing file**.
4. Select **everything inside** the folder (not the folder itself) and drag it into the browser window.
   Wait until all the files finish uploading.
5. Scroll down and click **Commit changes**.

### Step 4: check that the build file is there
1. Click the **Actions** tab at the top of your repository.
2. If you see a workflow called **Build mod jar**, go to Step 5.
3. If the Actions page is empty, the hidden `.github` folder did not upload. Do this instead:
   1. Go back to **Code**, click **Add file**, then **Create new file**.
   2. In the name box type exactly: `.github/workflows/build.yml`
      (type the `/` and GitHub makes the folders for you).
   3. Paste in the text below, then click **Commit changes**.

```
name: Build mod jar

on:
  push:
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 21
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: 8.10.2
      - name: Build
        run: gradle build --no-daemon
      - uses: actions/upload-artifact@v4
        with:
          name: mineralworks-jar
          path: build/libs/*.jar
```

### Step 5: wait for the build
1. In the **Actions** tab, click the newest run (it has a yellow dot while it works).
2. Wait about 5 to 15 minutes. A **green check** means it worked. A **red X** means it failed (see "If it fails").

### Step 6: download your mod
1. Click the finished (green) run.
2. Scroll to **Artifacts** at the bottom and click **mineralworks-jar**. A zip downloads.
3. Unzip it. Inside is `mineralworks-1.1.0.jar`. **That file is your mod.**

### Step 7: put it in your game
1. Open your Minecraft folder (in the launcher: your profile, then **Open folder**).
2. Open the `mods` folder (make it if it isn't there). Create's jar should already be in it.
3. Put `mineralworks-1.1.0.jar` in the same `mods` folder.
4. Start the game. In **Mods** you should see "Create: Mineral Works".
5. Find the machines in the creative tab **Create: Mineral Works**.

---

## Way 2: build it on your own computer

1. Install **Java 21 (JDK)**: download "Temurin 21" from adoptium.net and run the installer.
2. Install **Gradle** (version 8.10 or newer): from gradle.org/install (or `winget install Gradle.Gradle` on Windows).
3. Open a terminal inside this folder (on Windows: click the folder's address bar, type `cmd`, press Enter).
4. Type `gradle build` and press Enter. The first run downloads a lot and can take 5 to 15 minutes.
5. Your mod is `build/libs/mineralworks-1.1.0.jar`. Put it in your `mods` folder as in Step 7 above.

---

## If it fails (this is normal the first time)
This mod's code was written and checked by reading, but it has never been compiled. If the build fails:
1. On GitHub, open the red run and click the step marked with a red X (usually **Build**).
2. Copy the red error lines (about 20 lines around the first line starting with `error:`).
3. Paste them to Claude and ask for a fix. You will get an updated zip to upload the same way
   (upload and replace the changed files, and GitHub builds again).

If the error says it cannot find `create`, open `gradle.properties` and change `create_version=6.0.+`
to a specific version from https://maven.createmod.net/com/simibubi/create/create-1.21.1/

### If the error mentions "jei" or "mezz"
The mod includes an optional plugin that shows recipes in JEI. If the build stops with an error about `mezz.jei`,
do this: delete the folder `src/main/java/com/mineralworks/jei`, and delete the two lines containing `jei` in
`build.gradle` (and the `blamejared` line). Then build again. The mod works the same, just without recipes in JEI.

### If the error mentions "ponder"
The mod includes Ponder scenes (the animated how-to screens). If the build stops with an error in a file inside
`src/main/java/com/mineralworks/ponder`, do this: delete that `ponder` folder, and in
`src/main/java/com/mineralworks/client/MineralWorksClient.java` delete the line `PonderIndex.addPlugin(new MineralWorksPonder());`
and the two `import` lines that mention `MineralWorksPonder` and `PonderIndex`. Then build again. The machines work the
same, they just have no animated guide.

## If the game crashes on start
Check you have NeoForge 1.21.1 and Create 1.21.1 (version 6.0 or newer) installed, and only one copy of the jar in `mods`.
Send the crash report (in the `crash-reports` folder) to Claude.


## First-run test checklist (do these in order in a new creative world)
Stop at the first one that fails and tell me which number it was, plus anything shown in chat or in `logs/latest.log`.
1. The game starts and "Create: Mineral Works" appears in the Mods list.
2. Open the creative tab: all 10 blocks and 10 items are there with names and pictures (no purple/black squares).
3. Place a Rose Quartz Polisher with a shaft under it, power it with a creative motor, drop in rose quartz: it should make polished rose quartz.
4. Place an Ore Roaster, power it at 128 RPM, feed lava with a bucket and 4 gravel: you should get 4 tuff. Look at it with goggles.
5. Hold W over each machine in the inventory: a Ponder scene should open.
6. Open JEI (if installed) and press U on a machine: recipes appear.
7. Build a Deep Press at 256 RPM, feed 2 bone char + 1 iron nugget and 1000 mB lava: you should get a diamond scrap.
8. Put a Resonance Amplifier on a network with a generator, add crystal, flux and lava: goggles should show a bonus.
9. If Patchouli is installed, craft the guide book (book + polished rose quartz).
10. Check the advancements screen for a "Mineral Works" tab.

11. Craft the Production Planner (book + electron tube + brass sheet), right-click it, search Diamond and check that the machines and raw items per minute look sensible.
12. If EMI or REI is installed, open it and look up a Deep Press recipe: the Mineral Works category should show the inputs, lava and time.

When the build fails, the GitHub run also saves a file called `build-log`. Download it and paste the first lines that say "error".
