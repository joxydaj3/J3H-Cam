package com.joxy.j3hcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import android.content.Context;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.io.File;
import java.util.ArrayList;

public class MainActivity extends Activity {

    private ArrayList<Uri> photos = new ArrayList<Uri>();
    private boolean requestMode = false;
    private String requestAction;
    private Uri outputUri;
    private LinearLayout mainLayout;

    private int gold = Color.rgb(212, 175, 55);
    private int black = Color.rgb(15, 15, 15);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        requestAction = getIntent().getAction();

        requestMode =
            Intent.ACTION_GET_CONTENT.equals(requestAction) ||
            Intent.ACTION_PICK.equals(requestAction) ||
            MediaStore.ACTION_IMAGE_CAPTURE.equals(requestAction);

        if (requestMode) {
            outputUri = getIntent().getParcelableExtra(MediaStore.EXTRA_OUTPUT);
        }

        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE")
            != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                new String[]{"android.permission.READ_EXTERNAL_STORAGE"}, 100
            );
        } else {
            startApp();
        }
    }

    @Override
    public void onRequestPermissionsResult(
        int code, String[] permissions, int[] results) {

        super.onRequestPermissionsResult(code, permissions, results);

        if (code == 100) {
            if (results.length > 0 &&
                results[0] == PackageManager.PERMISSION_GRANTED) {
                startApp();
            } else {
                Toast.makeText(this,
                    "Precisamos de permissão para ver as fotografias.",
                    Toast.LENGTH_LONG).show();

                if (requestMode) {
                    setResult(RESULT_CANCELED);
                    finish();
                } else {
                    showHome();
                }
            }
        }
    }

    private void startApp() {
        if (requestMode) {
            showGallery();
        } else {
            showHome();
        }
    }

    private void prepareScreen() {
        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(18, 18, 18, 18);
        mainLayout.setBackgroundColor(Color.WHITE);
        setContentView(mainLayout);
    }

    private TextView makeText(String value, int size) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(black);
        text.setGravity(Gravity.CENTER);
        return text;
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(black);
        button.setBackgroundColor(gold);
        return button;
    }

    private void showHome() {
        prepareScreen();

        LogoView logo = new LogoView(this);
        mainLayout.addView(logo,
            new LinearLayout.LayoutParams(-1, 180));

        TextView welcome = makeText(
            "Bem-vindo ao J3H Cam", 22);
        mainLayout.addView(welcome);

        TextView description = makeText(
            "As suas fotografias num só lugar.", 15);
        mainLayout.addView(description);

        Button select = makeButton("Selecionar fotografias");
        mainLayout.addView(select);

        Button add = makeButton("Adicionar fotografias");
        mainLayout.addView(add);

        Button mine = makeButton("Minhas fotografias");
        mainLayout.addView(mine);

        Button help = makeButton("Como utilizar");
        mainLayout.addView(help);

        Button about = makeButton("Informações / Sobre");
        mainLayout.addView(about);

        select.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showGallery();
            }
        });

        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showGallery();
            }
        });

        mine.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showGallery();
            }
        });

        help.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showHelp();
            }
        });

        about.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showAbout();
            }
        });
    }

    private void showGallery() {
        prepareScreen();

        TextView title = makeText("Minhas fotografias", 22);
        mainLayout.addView(title);

        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setVerticalSpacing(8);
        grid.setHorizontalSpacing(8);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        mainLayout.addView(grid,
            new LinearLayout.LayoutParams(-1, 0, 1));

        Button back = makeButton("Voltar");
        mainLayout.addView(back);

        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (requestMode) {
                    setResult(RESULT_CANCELED);
                    finish();
                } else {
                    showHome();
                }
            }
        });

        loadPhotos(grid);
    }

    private void loadPhotos(final GridView grid) {
        photos.clear();

        final ArrayList<String> names = new ArrayList<String>();

        Cursor cursor = getContentResolver().query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            new String[]{
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME
            },
            null, null,
            MediaStore.Images.Media.DATE_ADDED + " DESC"
        );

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

        if (photos.size() == 0) {
            TextView empty = makeText(
                "Ainda não foram encontradas fotografias.", 16);
            mainLayout.addView(empty);
            return;
        }

        BaseAdapter adapter = new BaseAdapter() {

            public int getCount() {
                return photos.size();
            }

            public Object getItem(int position) {
                return photos.get(position);
            }

            public long getItemId(int position) {
                return position;
            }

            public View getView(int position, View oldView,
                                android.view.ViewGroup parent) {

                ImageView image;

                if (oldView instanceof ImageView) {
                    image = (ImageView) oldView;
                } else {
                    image = new ImageView(MainActivity.this);
                    image.setLayoutParams(new GridView.LayoutParams(
                        -1, 110));
                    image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                }

                image.setImageURI(photos.get(position));
                return image;
            }
        };

        grid.setAdapter(adapter);

        grid.setOnItemClickListener(
            new AdapterView.OnItemClickListener() {
                public void onItemClick(
                    AdapterView<?> parent, View view,
                    int position, long id) {

                    selectPhoto(photos.get(position));
                }
            }
        );
    }

    private void selectPhoto(Uri photo) {

        if (requestMode) {
            if (MediaStore.ACTION_IMAGE_CAPTURE.equals(requestAction)
                && outputUri != null) {

                if (copyPhoto(photo, outputUri)) {
                    setResult(RESULT_OK);
                } else {
                    Toast.makeText(this,
                        "Não foi possível entregar a fotografia.",
                        Toast.LENGTH_LONG).show();
                    setResult(RESULT_CANCELED);
                }

            } else {
                Intent result = new Intent();
                result.setDataAndType(photo, "image/*");
                result.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
                setResult(RESULT_OK, result);
            }

            finish();

        } else {
            showPreview(photo);
        }
    }

    private boolean copyPhoto(Uri source, Uri destination) {
        InputStream input = null;
        OutputStream output = null;

        try {
            input = getContentResolver().openInputStream(source);

            if ("file".equals(destination.getScheme())) {
                output = new FileOutputStream(
                    new File(destination.getPath()));
            } else {
                output = getContentResolver().openOutputStream(destination);
            }

            if (input == null || output == null) {
                return false;
            }

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) > 0) {
                output.write(buffer, 0, length);
            }

            output.flush();
            return true;

        } catch (Exception e) {
            return false;

        } finally {
            try {
                if (input != null) input.close();
                if (output != null) output.close();
            } catch (Exception e) {
            }
        }
    }

    private void showPreview(Uri photo) {
        prepareScreen();

        TextView title = makeText("Pré-visualização", 22);
        mainLayout.addView(title);

        ImageView preview = new ImageView(this);
        preview.setImageURI(photo);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);

        mainLayout.addView(preview,
            new LinearLayout.LayoutParams(-1, 0, 1));

        Button back = makeButton("Voltar à galeria");
        mainLayout.addView(back);

        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showGallery();
            }
        });
    }

    private void showHelp() {
        new AlertDialog.Builder(this)
            .setTitle("Como utilizar o J3H Cam")
            .setMessage(
                "1. Abra o J3H Cam.\n\n" +
                "2. Escolha 'Selecionar fotografias'.\n\n" +
                "3. Toque na fotografia desejada.\n\n" +
                "4. Quando outra aplicação permitir escolher " +
                "uma imagem, o J3H Cam poderá aparecer como opção.\n\n" +
                "Nota: algumas aplicações e páginas de Internet " +
                "utilizam a própria câmara e não permitem escolher " +
                "uma aplicação externa."
            )
            .setPositiveButton("Entendi", null)
            .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
            .setTitle("Sobre o J3H Cam")
            .setMessage(
                "J3H Cam\n\n" +
                "Uma aplicação para visualizar e selecionar " +
                "fotografias do seu telefone.\n\n" +
                "Criado por Joxy Da J3."
            )
            .setPositiveButton("Fechar", null)
            .show();
    }

    private class LogoView extends View {

        private Paint paint = new Paint(3);

        public LogoView(Context context) {
            super(context);
        }

        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            canvas.drawColor(black);

            float centerX = getWidth() / 2;
            float centerY = getHeight() / 2;

            paint.setColor(gold);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5);

            canvas.drawCircle(centerX, centerY - 20, 55, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(30);
            paint.setFakeBoldText(true);

            canvas.drawText("J3H", centerX, centerY - 10, paint);

            paint.setTextSize(19);
            canvas.drawText("CAM", centerX, centerY + 25, paint);

            paint.setTextSize(15);
            canvas.drawText("J3H CAM", centerX, getHeight() - 15, paint);
        }
    }
            }
