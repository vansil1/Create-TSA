package de.silvan.createtsa.audio;

import java.io.*;
import java.util.regex.Pattern;

/** Shared limits for both network directions and disk storage. */
public final class AudioRules {
    public static final int CHUNK = 24000, MAX_FILE = 4 * 1024 * 1024, MAX_TOTAL = 32 * 1024 * 1024, MAX_FILES = 256;
    private static final Pattern PATH = Pattern.compile("(?:departure|announcements/(?:gong|next_stop|arrival|signal_delay|exit_left|exit_right|exit_both|stations/[a-z0-9_]+|complete/[a-z0-9_]+/(?:next_stop|arrival)))\\.ogg");
    public static boolean validPath(String path) { return path != null && path.length() <= 180 && PATH.matcher(path).matches(); }
    public static boolean validOgg(byte[] b) {
        // Identification packet of Ogg Vorbis: reject other codecs, stereo and implausible rates.
        if (b.length < 58 || b.length > MAX_FILE || b[0]!='O' || b[1]!='g' || b[2]!='g' || b[3]!='S' || b[4]!=0) return false;
        int p = 27 + (b[26]&255);
        if (p+30 > b.length || b[p]!=1 || b[p+1]!='v' || b[p+2]!='o' || b[p+3]!='r' || b[p+4]!='b' || b[p+5]!='i' || b[p+6]!='s' || b[p+11]!=1) return false;
        int rate=(b[p+12]&255)|((b[p+13]&255)<<8)|((b[p+14]&255)<<16)|((b[p+15]&255)<<24);
        return rate>=8000 && rate<=48000;
    }
    public static byte[] readLimited(InputStream in) throws IOException {
        byte[] b=in.readNBytes(MAX_FILE+1);
        if (!validOgg(b)) throw new IOException("Nur OGG Vorbis, Mono, 8–48 kHz, maximal 4 MiB.");
        return b;
    }
    private AudioRules() {}
}
