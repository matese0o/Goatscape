import java.net.URL;
import javax.sound.sampled.*;

/**
 * Background music and sound effects, with volumes from {@link Save}.
 * Singleton: there is one audio system, so there is one manager, from {@link #getInstance()}.
 */
public final class MusicManager implements SoundPlayer {

    private static final MusicManager INSTANCE = new MusicManager();

    private MusicManager() {}

    public static MusicManager getInstance() {
        return INSTANCE;
    }

    /** Loudness of the music at full volume, in decibels. */
    private static final float MUSIC_BASE_DB = -8f;

    private Clip clip;
    private String current;
    /** Bumped by every play or stop, so a track that finishes loading late is dropped. */
    private int generation;

    /**
     * Starts a track, unless that same track is already playing. The track
     * loads in the background, so the screen never waits for it: in the
     * browser version a music file has to download first.
     */
    public synchronized void playMusic(String fileName, boolean loop) {
        if (fileName.equals(current)) return;
        stopMusic();
        current = fileName;
        if (App.isWeb()) {
            WebAudio.playMusic(fileName, loop, Save.get().musicLevel());
            return;
        }
        int ticket = generation;
        Thread loader = new Thread(() -> load(fileName, loop, ticket), "music-loader");
        loader.setDaemon(true);
        loader.start();
    }

    private void load(String fileName, boolean loop, int ticket) {
        try {
            URL url = getClass().getResource("/assets/audio/" + fileName);
            if (url == null) {
                System.out.println("Music file not found: " + fileName);
                return;
            }
            AudioInputStream in = AudioSystem.getAudioInputStream(url);
            Clip loaded = clipFor(in.getFormat());
            loaded.open(in);
            synchronized (this) {
                if (ticket != generation) {      // another track was asked for meanwhile
                    loaded.close();
                    return;
                }
                clip = loaded;
                applyMusicVolume();
                if (loop) clip.loop(Clip.LOOP_CONTINUOUSLY);
                else clip.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void stopMusic() {
        generation++;
        if (App.isWeb() && current != null) WebAudio.stopMusic();
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
        current = null;
    }

    /** Re-reads the music volume setting and applies it to the playing track. */
    public synchronized void applyMusicVolume() {
        if (App.isWeb()) {
            WebAudio.setMusicLevel(Save.get().musicLevel());
            return;
        }
        setGain(clip, MUSIC_BASE_DB, Save.get().musicLevel());
    }

    /** Plays a synthesised effect (see {@link Sfx}) or a WAV file from assets/audio. */
    @Override
    public void playSFX(String name) {
        int level = Save.get().sfxLevel();
        if (level <= 0) return;
        if (App.isWeb()) {
            WebAudio.playSound(name, level);
            return;
        }
        try {
            Clip sfx;
            byte[] pcm = Sfx.get(name);
            if (pcm != null) {
                sfx = clipFor(Sfx.FORMAT);
                sfx.open(Sfx.FORMAT, pcm, 0, pcm.length);
            } else {
                URL url = getClass().getResource("/assets/audio/" + name);
                if (url == null) {
                    System.out.println("SFX not found: " + name);
                    return;
                }
                AudioInputStream in = AudioSystem.getAudioInputStream(url);
                sfx = clipFor(in.getFormat());
                sfx.open(in);
            }
            setGain(sfx, 0f, level);
            sfx.addLineListener(e -> {
                if (e.getType() == LineEvent.Type.STOP) sfx.close();
            });
            sfx.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * A clip for sound in this format. Asking with the format, rather than for
     * any clip, also works in the browser version (CheerpJ), which has no
     * default clip format.
     */
    private static Clip clipFor(AudioFormat format) throws LineUnavailableException {
        return (Clip) AudioSystem.getLine(new DataLine.Info(Clip.class, format));
    }

    /** Sets a line's gain from a 0-10 volume level. */
    private static void setGain(Line line, float baseDb, int level) {
        if (line == null || !line.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) line.getControl(FloatControl.Type.MASTER_GAIN);
        float db = level <= 0 ? gain.getMinimum()
                : baseDb + 20f * (float) Math.log10(level / 10.0);
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
    }
}
