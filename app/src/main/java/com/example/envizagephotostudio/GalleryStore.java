package com.example.envizagephotostudio;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The studio's photo gallery. Photos come from two places:
 *  - photos the admin adds from the phone, copied into the app's private storage
 *    (newest first), and
 *  - photos bundled with the app in app/src/main/assets/gallery/.
 */
public final class GalleryStore {

    private static final String ASSET_DIR = "gallery";
    private static final String[] IMAGE_EXT = {".jpg", ".jpeg", ".png", ".webp"};

    public static final class Photo {
        /** Loadable by Glide: file:///... or file:///android_asset/... */
        public final String uri;
        /** Non-null only for admin-added photos, which can be deleted. */
        public final File file;

        Photo(String uri, File file) {
            this.uri = uri;
            this.file = file;
        }
    }

    private GalleryStore() { }

    private static File localDir(Context context) {
        File dir = new File(context.getFilesDir(), "gallery");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    private static boolean isImage(String name) {
        String lower = name.toLowerCase(Locale.US);
        for (String ext : IMAGE_EXT) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    public static List<Photo> load(Context context) {
        List<Photo> photos = new ArrayList<>();

        File[] files = localDir(context).listFiles();
        if (files != null) {
            Arrays.sort(files, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    return Long.compare(b.lastModified(), a.lastModified());
                }
            });
            for (File f : files) {
                if (f.isFile() && isImage(f.getName())) {
                    photos.add(new Photo(Uri.fromFile(f).toString(), f));
                }
            }
        }

        try {
            String[] assets = context.getAssets().list(ASSET_DIR);
            if (assets != null) {
                Arrays.sort(assets);
                for (String name : assets) {
                    if (isImage(name)) {
                        photos.add(new Photo("file:///android_asset/" + ASSET_DIR + "/" + name, null));
                    }
                }
            }
        } catch (IOException ignored) {
            // No bundled photos
        }
        return photos;
    }

    /**
     * Copies the chosen images into the gallery. Does disk I/O: call off the main thread.
     * @return how many photos were added
     */
    public static int importPhotos(Context context, List<Uri> uris) {
        File dir = localDir(context);
        int added = 0;
        long stamp = System.currentTimeMillis();
        for (int i = 0; i < uris.size(); i++) {
            File out = new File(dir, "photo_" + stamp + "_" + i + ".jpg");
            InputStream in = null;
            OutputStream os = null;
            try {
                in = context.getContentResolver().openInputStream(uris.get(i));
                if (in == null) continue;
                os = new FileOutputStream(out);
                byte[] buf = new byte[16 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    os.write(buf, 0, n);
                }
                added++;
            } catch (IOException | SecurityException e) {
                //noinspection ResultOfMethodCallIgnored
                out.delete();
            } finally {
                closeQuietly(in);
                closeQuietly(os);
            }
        }
        return added;
    }

    private static void closeQuietly(java.io.Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (IOException ignored) {
            }
        }
    }
}
