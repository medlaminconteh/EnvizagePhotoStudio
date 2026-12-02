package com.example.envizagephotostudio;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The studio's photo gallery.
 * Customers (from the home screen) can browse and view photos.
 * Admins (from the dashboard, EXTRA_ADMIN = true) can also add and delete photos.
 */
public class GalleryActivity extends AppCompatActivity {

    public static final String EXTRA_ADMIN = "admin";
    private static final int REQ_PICK_PHOTOS = 42;

    private boolean adminMode;
    private final List<GalleryStore.Photo> photos = new ArrayList<>();
    private PhotoAdapter adapter;
    private TextView subtitle, emptySub;
    private View emptyState, progress, addEmptyButton;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gallery);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#4A2C63"));
        }

        adminMode = getIntent().getBooleanExtra(EXTRA_ADMIN, false);

        subtitle = findViewById(R.id.gallerySubtitle);
        emptyState = findViewById(R.id.galleryEmpty);
        emptySub = findViewById(R.id.galleryEmptySub);
        progress = findViewById(R.id.galleryProgress);
        addEmptyButton = findViewById(R.id.btnAddPhotosEmpty);

        ((TextView) findViewById(R.id.galleryTitle))
                .setText(adminMode ? R.string.gallery_manage_title : R.string.gallery_title);
        emptySub.setText(adminMode ? R.string.gallery_empty_admin : R.string.gallery_empty_customer);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        View.OnClickListener pick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickPhotos();
            }
        };
        View addButton = findViewById(R.id.btnAddPhotos);
        addButton.setVisibility(adminMode ? View.VISIBLE : View.GONE);
        addButton.setOnClickListener(pick);
        addEmptyButton.setOnClickListener(pick);

        RecyclerView grid = findViewById(R.id.photoGrid);
        grid.setLayoutManager(new GridLayoutManager(this, 3));
        adapter = new PhotoAdapter();
        grid.setAdapter(adapter);

        // First launch: copy the demo photos in (off the main thread), then show the grid
        progress.setVisibility(View.VISIBLE);
        io.execute(new Runnable() {
            @Override
            public void run() {
                GalleryStore.seedDemoPhotosIfNeeded(getApplicationContext());
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        reload();
                    }
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }

    private void reload() {
        photos.clear();
        photos.addAll(GalleryStore.load(this));
        adapter.notifyDataSetChanged();

        String count = getResources().getQuantityString(R.plurals.gallery_count, photos.size(), photos.size());
        subtitle.setText(adminMode && !photos.isEmpty()
                ? count + " · " + getString(R.string.gallery_admin_hint) : count);
        subtitle.setSelected(true);

        boolean empty = photos.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        addEmptyButton.setVisibility(empty && adminMode ? View.VISIBLE : View.GONE);
    }

    private void pickPhotos() {
        Intent intent = new Intent(Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_GET_CONTENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent, getString(R.string.add_photos)), REQ_PICK_PHOTOS);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_PHOTOS || resultCode != RESULT_OK || data == null) return;

        final List<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                uris.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) return;

        progress.setVisibility(View.VISIBLE);
        io.execute(new Runnable() {
            @Override
            public void run() {
                final int added = GalleryStore.importPhotos(getApplicationContext(), uris);
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        reload();
                        Toast.makeText(GalleryActivity.this, added == 0
                                        ? getString(R.string.photos_added_none)
                                        : getResources().getQuantityString(R.plurals.photos_added, added, added),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void openViewer(int position) {
        ArrayList<String> uris = new ArrayList<>();
        for (GalleryStore.Photo p : photos) uris.add(p.uri);
        Intent i = new Intent(this, PhotoViewerActivity.class);
        i.putStringArrayListExtra(PhotoViewerActivity.EXTRA_URIS, uris);
        i.putExtra(PhotoViewerActivity.EXTRA_POSITION, position);
        startActivity(i);
    }

    private void confirmDelete(final GalleryStore.Photo photo) {
        if (photo.file == null) {
            Toast.makeText(this, R.string.bundled_photo_locked, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_photo_title)
                .setMessage(R.string.delete_photo_msg)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (photo.file.delete()) {
                            Toast.makeText(GalleryActivity.this, R.string.photo_deleted, Toast.LENGTH_SHORT).show();
                        }
                        reload();
                    }
                })
                .show();
    }

    private class PhotoAdapter extends RecyclerView.Adapter<PhotoAdapter.Holder> {

        class Holder extends RecyclerView.ViewHolder {
            final ImageView image;

            Holder(View v) {
                super(v);
                image = v.findViewById(R.id.photo);
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_gallery_photo, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull final Holder h, int position) {
            GalleryStore.Photo p = photos.get(position);
            Glide.with(h.image)
                    .load(p.uri)
                    .centerCrop()
                    .placeholder(R.drawable.bg_photo_placeholder)
                    .into(h.image);

            View card = (View) h.image.getParent().getParent();
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int pos = h.getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) openViewer(pos);
                }
            });
            if (adminMode) {
                card.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        int pos = h.getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) confirmDelete(photos.get(pos));
                        return true;
                    }
                });
            } else {
                card.setOnLongClickListener(null);
                card.setLongClickable(false);
            }
        }

        @Override
        public int getItemCount() {
            return photos.size();
        }
    }
}
