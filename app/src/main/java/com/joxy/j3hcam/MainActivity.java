package com.joxy.j3hcam;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;

public class MainActivity extends Activity {

    private ArrayList<Uri> photos = new ArrayList<Uri>();
    private ListView list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(20, 20, 20, 20);

        TextView title = new TextView(this);
        title.setText("J3H Cam");
        title.setTextSize(26);

        TextView subtitle = new TextView(this);
        subtitle.setText("Escolha uma fotografia");
        subtitle.setTextSize(16);

        list = new ListView(this);

        layout.addView(title);
        layout.addView(subtitle);
        layout.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(layout);

        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE")
            != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                new String[]{"android.permission.READ_EXTERNAL_STORAGE"}, 100
            );
        } else {
            loadPhotos();
        }
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);

        if (requestCode == 100 && results.length > 0 &&
            results[0] == PackageManager.PERMISSION_GRANTED) {
            loadPhotos();
        }
    }

    private void loadPhotos() {
        photos.clear();

        Cursor cursor = getContentResolver().query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            new String[]{
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME
            },
            null, null,
            MediaStore.Images.Media.DATE_ADDED + " DESC"
        );

        ArrayList<String> names = new ArrayList<String>();

        if (cursor != null) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String name = cursor.getString(1);

                Uri uri = Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    String.valueOf(id)
                );

                photos.add(uri);
                names.add(name == null ? "Fotografia" : name);
            }
            cursor.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
            this,
            android.R.layout.simple_list_item_1,
            names
        );

        list.setAdapter(adapter);

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(
                AdapterView<?> parent, View view, int position, long id) {
                selectPhoto(photos.get(position));
            }
        });
    }

    private void selectPhoto(Uri photo) {
        Intent result = new Intent();
        result.setDataAndType(photo, "image/*");
        result.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        setResult(RESULT_OK, result);
        finish();
    }
          }
