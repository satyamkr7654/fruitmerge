package com.satyam.fruitmerge.audio;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.satyam.fruitmerge.constants.GameConstants;
import com.satyam.fruitmerge.managers.GameAssetManager;
import com.satyam.fruitmerge.save.SaveManager;

/**
 * GOAL (Module 5 scope):
 * The class every prior module's Javadoc has been pointing to:
 * GameAssetManager already exposed getSound()/getMusic() since Module 1
 * ("Actual ... paths get queued once we bring in ... audio (Module 5)
 * files"), MainMenuScreen already wired Sound/Music toggle buttons
 * straight into SaveManager since Module 4 ("Module 5's AudioManager only
 * has to read these, never build settings UI itself"), and
 * GameContactListener's postSolve has sat empty since Module 2
 * ("Reserved for future use - e.g. triggering a hard collision sound
 * above an impulse threshold - Module 5"). This class is where all three
 * of those loose threads finally get tied together.
 *
 * WHY A SINGLETON (same reasoning as GameStateManager/SaveManager)?
 * Sounds/music get triggered from several unrelated places (GameScreen,
 * GameHud, MainMenuScreen, GameOverScreen, GameContactListener) - passing
 * one shared instance through every constructor would be a lot of extra
 * plumbing for something that is naturally one-per-app, exactly like the
 * save file.
 *
 * WHY DOES THIS CLASS OWN A GameAssetManager REFERENCE INSTEAD OF LOADING
 * FILES ITSELF?
 * GameAssetManager already wraps LibGDX's own AssetManager specifically so
 * nothing else in the codebase touches raw file paths or a second
 * AssetManager instance - AudioManager just queues its own handful of
 * clips through that one shared loader, the same way a future Module 6
 * would queue textures through it.
 *
 * WHY CHECK SaveManager's isSoundEnabled()/isMusicEnabled() ON EVERY PLAY
 * CALL INSTEAD OF ONCE AT STARTUP?
 * The Main Menu's Sound/Music toggle buttons (Module 4) can flip these at
 * any time, including mid-run. Checking fresh every time means toggling
 * Sound off instantly silences the very next merge/drop - no restart, no
 * extra "did settings change?" plumbing anywhere else.
 */
public class AudioManager {

    private static AudioManager instance;

    private final GameAssetManager assetManager;
    private final SaveManager saveManager;

    private Music currentMusic;
    private String currentMusicPath;

    private AudioManager() {
        this.assetManager = GameAssetManager.getInstance();
        this.saveManager = SaveManager.getInstance();
    }

    public static AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    /**
     * Queues every clip this game uses. Call once from
     * FruitMergeGame.create(), then finish loading (see GameAssetManager's
     * finishLoadingBlocking()) BEFORE the first Screen is shown - a few
     * short WAV files load fast enough that a real progress-bar loading
     * screen isn't worth building yet (Module 6 territory once real art
     * assets show up).
     */
    public void queueAssets() {
        assetManager.queueAsset(GameConstants.AUDIO_DROP, Sound.class);
        assetManager.queueAsset(GameConstants.AUDIO_MERGE, Sound.class);
        assetManager.queueAsset(GameConstants.AUDIO_MERGE_MAX, Sound.class);
        assetManager.queueAsset(GameConstants.AUDIO_BUTTON, Sound.class);
        assetManager.queueAsset(GameConstants.AUDIO_PAUSE, Sound.class);
        assetManager.queueAsset(GameConstants.AUDIO_GAME_OVER, Sound.class);
        assetManager.queueAsset(GameConstants.AUDIO_THUD, Sound.class);
        assetManager.queueAsset(GameConstants.AUDIO_MUSIC_MENU, Music.class);
        assetManager.queueAsset(GameConstants.AUDIO_MUSIC_GAME, Music.class);
    }

    // ---------------- One-shot SFX ----------------

    /** InputManager's drop-cooldown already prevents spam - this just plays the clip. */
    public void playDrop() {
        playSfx(GameConstants.AUDIO_DROP, 1f);
    }

    /**
     * Pitch-shifts the shared merge clip based on how advanced the
     * RESULTING level is (0 = just-merged-into-SPROUT, up to the highest
     * non-bonus level) - so late-game merges sound audibly bigger without
     * needing a dozen separate recorded clips.
     */
    public void playMerge(int resultingLevelOrdinal, int maxLevelOrdinal) {
        float t = maxLevelOrdinal <= 0
                ? 0f
                : Math.max(0f, Math.min(1f, resultingLevelOrdinal / (float) maxLevelOrdinal));
        float pitch = GameConstants.MERGE_PITCH_MIN
                + t * (GameConstants.MERGE_PITCH_MAX - GameConstants.MERGE_PITCH_MIN);
        playSfx(GameConstants.AUDIO_MERGE, pitch);
    }

    /** The INFINITY_FRUIT + INFINITY_FRUIT bonus payout gets its own bigger fanfare, no pitch math needed. */
    public void playMaxLevelMerge() {
        playSfx(GameConstants.AUDIO_MERGE_MAX, 1f);
    }

    /** Every Scene2D TextButton across every screen (Menu/HUD/GameOver) routes its click through here. */
    public void playButtonClick() {
        playSfx(GameConstants.AUDIO_BUTTON, 1f);
    }

    public void playPause() {
        playSfx(GameConstants.AUDIO_PAUSE, 1f);
    }

    public void playGameOver() {
        playSfx(GameConstants.AUDIO_GAME_OVER, 1f);
    }

    /** GameContactListener's postSolve calls this above GameConstants.HARD_COLLISION_IMPULSE_THRESHOLD. */
    public void playThud() {
        playSfx(GameConstants.AUDIO_THUD, 1f);
    }

    private void playSfx(String path, float pitch) {
        if (!saveManager.isSoundEnabled()) {
            return;
        }
        Sound sound = assetManager.getSound(path);
        long soundId = sound.play(GameConstants.SFX_VOLUME);
        sound.setPitch(soundId, pitch);
    }

    // ---------------- Looping background music ----------------

    /**
     * Starts looping the given music track, unless it's already the one
     * currently playing (so re-calling this from Screen.show() every time
     * a Pause overlay closes doesn't restart the track from 0). Respects
     * the Music toggle immediately - if music is off, the track is
     * loaded/queued-ready but simply not started, so flipping the toggle
     * on mid-run can resume it without reloading anything.
     */
    public void playMusic(String path) {
        if (path.equals(currentMusicPath) && currentMusic != null && currentMusic.isPlaying()) {
            return;
        }
        stopMusic();
        currentMusicPath = path;
        currentMusic = assetManager.getMusic(path);
        currentMusic.setLooping(true);
        currentMusic.setVolume(GameConstants.MUSIC_VOLUME);
        if (saveManager.isMusicEnabled()) {
            currentMusic.play();
        }
    }

    public void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
        }
        currentMusic = null;
        currentMusicPath = null;
    }

    /**
     * Call right after the Music toggle button flips (MainMenuScreen) so
     * an already-playing track is muted/resumed instantly, instead of
     * only taking effect the next time playMusic() happens to be called.
     */
    public void refreshMusicVolume() {
        if (currentMusic == null) {
            return;
        }
        if (saveManager.isMusicEnabled()) {
            currentMusic.setVolume(GameConstants.MUSIC_VOLUME);
            if (!currentMusic.isPlaying()) {
                currentMusic.play();
            }
        } else {
            currentMusic.pause();
        }
    }
}
