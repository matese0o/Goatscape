import java.io.ByteArrayInputStream;
import java.io.File;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * Saves each sound effect that {@link Sfx} synthesises as a WAV file, for the
 * browser version, where the page plays them. Used by server/make-web-audio.sh.
 *
 * Usage: java ExportSfx <folder> <name>...
 */
public class ExportSfx {
    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        for (int i = 1; i < args.length; i++) {
            byte[] pcm = Sfx.get(args[i]);
            if (pcm == null) throw new IllegalArgumentException("Not a synthesised effect: " + args[i]);
            long frames = pcm.length / Sfx.FORMAT.getFrameSize();
            try (AudioInputStream in = new AudioInputStream(new ByteArrayInputStream(pcm), Sfx.FORMAT, frames)) {
                AudioSystem.write(in, AudioFileFormat.Type.WAVE, new File(dir, args[i] + ".wav"));
            }
        }
    }
}
