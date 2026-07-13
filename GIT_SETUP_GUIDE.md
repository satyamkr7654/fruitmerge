# FruitMergeGame — GitHub Upload + Play-Link Setup Guide

This gives you **two ways** for anyone to play:
1. **Browser link** (GitHub Pages) — open a URL, play instantly, no download.
2. **Downloadable jar** (GitHub Releases) — download one file, run `java -jar FruitMergeGame.jar`.

Both are built **automatically** by GitHub Actions — you don't build anything locally.

---

## Step 1 — Create the GitHub repo

1. Go to https://github.com/new
2. Repository name: `FruitMergeGame` (or whatever you like)
3. Keep it **Public** (Pages/Releases links only work publicly on the free tier)
4. Do NOT check "Add a README" — you already have one. Click **Create repository**.

---

## Step 2 — Push this project

Open a terminal inside the `FruitMergeGame` project folder and run:

```bash
git init
git add .
git commit -m "Initial commit: FruitMergeGame with desktop + web build"
git branch -M main
git remote add origin https://github.com/<your-username>/FruitMergeGame.git
git push -u origin main
```

Replace `<your-username>` with your actual GitHub username.

---

## Step 3 — Turn on GitHub Pages (for the browser link)

1. On your repo page: **Settings → Pages**
2. Under "Build and deployment" → Source: select **GitHub Actions**
3. That's it — the push you just did already triggered `.github/workflows/deploy-pages.yml`.
4. Go to the **Actions** tab and watch the "Deploy web build to GitHub Pages" run finish (takes a few minutes — GWT compiling to JS is slow the first time).
5. Once it's green, your play link will be:
   ```
   https://<your-username>.github.io/FruitMergeGame/
   ```

---

## Step 4 — Get a downloadable jar (for the download-and-run link)

Tag a version to trigger the release build:

```bash
git tag v1.0.0
git push origin v1.0.0
```

This triggers `.github/workflows/release.yml`, which builds `FruitMergeGame.jar` and attaches it to a new entry under your repo's **Releases** tab. Anyone can download it and run:

```bash
java -jar FruitMergeGame.jar
```

They need **Java 17 or newer** installed — that's the only requirement (no separate LWJGL/Box2D setup needed, everything's bundled inside the jar).

---

## Important honest note about the web build

**Update:** the first attempt used a GWT Gradle plugin coordinate (`de.richsource.gradle.plugins:gwt-gradle-plugin:0.6`) hosted on JCenter, which shut down years ago — that's the "could not resolve" error you hit. Fixed by switching to `org.docstr:gwt-gradle-plugin` (the actively maintained fork of the same plugin, published on Maven Central), and correcting the GWT version to `2.8.2` — the version libGDX 1.12.1's official GWT backend was actually built against (I'd initially set `2.10.0`, which was wrong). Also lowered the whole project's Java language level to 8, since GWT 2.8.2 only supports up to Java 8, and `:html` depends on `:core` needing to compile at the same level.

I still could **not** compile/run this myself in this sandbox (no internet access to Maven Central/Gradle Plugin Portal, no local JDK compiler) — so the next Actions run is the real test. If it fails again, send me the Actions log and I'll fix it from there. Likely remaining risk areas, in order:
- The GWT compiler itself (not just your code) can be picky about which JDK runs it — I've set the Pages workflow to JDK 11 as a safe middle ground for GWT 2.8.2. If it errors with something like `InaccessibleObjectException` or reflection access errors, that's this issue, and I can add JVM flags to work around it.
- WAV audio may not play in all browsers the same way it does on desktop (browsers vary in codec support) — if sound is silent on web, that's the next thing to fix, separately from the build itself

None of this affects the desktop jar path — that one's a plain Gradle jar task and will work regardless.
