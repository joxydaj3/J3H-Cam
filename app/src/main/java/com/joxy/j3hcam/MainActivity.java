package com.joxy.j3hcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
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

public class MainActivity extends Activity {

    private int gold = Color.rgb(212, 175, 55);
    private int black = Color.rgb(15, 15, 15);

    private boolean requestMode = false;
    private String requestAction;
    private Uri outputUri;

    private LinearLayout mainLayout;

    private static final int PICK_IMAGE = 200;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        requestAction = getIntent().getAction();

        requestMode =
            Intent.ACTION_GET_CONTENT.equals(requestAction) ||
            Intent.ACTION_PICK.equals(requestAction) ||
            MediaStore.ACTION_IMAGE_CAPTURE.equals(requestAction);

        if (requestMode) {
            outputUri = getIntent().getParcelableExtra(
                MediaStore.EXTRA_OUTPUT
            );

            openPhoneGallery();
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
        mainLayout.addView(
            logo,
            new LinearLayout.LayoutParams(-1, 180)
        );

        TextView welcome = makeText(
            "Bem-vindo ao J3H Cam", 22
        );
        mainLayout.addView(welcome);

        TextView description = makeText(
            "As suas fotografias num só lugar.", 15
        );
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
                openPhoneGallery();
            }
        });

        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openPhoneGallery();
            }
        });

        mine.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openPhoneGallery();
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

    private void openPhoneGallery() {
        try {
            Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT
            );

            intent.addCategory(
                Intent.CATEGORY_OPENABLE
            );

            intent.setType("image/*");

            startActivityForResult(intent, PICK_IMAGE);

        } catch (Exception e) {
            Toast.makeText(
                this,
                "Não foi possível abrir o seletor de fotografias.",
                Toast.LENGTH_LONG
            ).show();

            if (requestMode) {
                setResult(RESULT_CANCELED);
                finish();
            }
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(
            requestCode, resultCode, data
        );

        if (requestCode == PICK_IMAGE) {

            if (resultCode == RESULT_OK &&
                data != null &&
                data.getData() != null) {

                Uri photo = data.getData();

                if (requestMode) {
                    returnPhoto(photo);
                } else {
                    showPreview(photo);
                }

            } else if (requestMode) {
                setResult(RESULT_CANCELED);
                finish();
            }
        }
    }

    private void returnPhoto(Uri photo) {

        if (MediaStore.ACTION_IMAGE_CAPTURE.equals(requestAction)
            && outputUri != null) {

            if (copyPhoto(photo, outputUri)) {
                setResult(RESULT_OK);
            } else {
                Toast.makeText(
                    this,
                    "Não foi possível entregar a fotografia.",
                    Toast.LENGTH_LONG
                ).show();

                setResult(RESULT_CANCELED);
            }

        } else {
            Intent result = new Intent();
            result.setDataAndType(photo, "image/*");
            result.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            setResult(RESULT_OK, result);
        }

        finish();
    }

    private boolean copyPhoto(Uri source, Uri destination) {

        InputStream input = null;
        OutputStream output = null;

        try {
            input = getContentResolver().openInputStream(source);

            if ("file".equals(destination.getScheme())) {
                output = new FileOutputStream(
                    new File(destination.getPath())
                );
            } else {
                output = getContentResolver().openOutputStream(
                    destination
                );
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

        TextView title = makeText(
            "Fotografia selecionada", 22
        );
        mainLayout.addView(title);

        ImageView preview = new ImageView(this);
        preview.setImageURI(photo);
        preview.setScaleType(
            ImageView.ScaleType.FIT_CENTER
        );

        mainLayout.addView(
            preview,
            new LinearLayout.LayoutParams(-1, 0, 1)
        );

        Button back = makeButton("Voltar ao início");
        mainLayout.addView(back);

        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showHome();
            }
        });
    }

    private void showHelp() {
        new AlertDialog.Builder(this)
            .setTitle("Como utilizar o J3H Cam")
            .setMessage(
                "1. Abra o J3H Cam.\n\n" +
                "2. Escolha Selecionar fotografias.\n\n" +
                "3. O Android abrirá o seletor de imagens.\n\n" +
                "4. Escolha uma fotografia.\n\n" +
                "5. A fotografia aparecerá no J3H Cam.\n\n" +
                "O J3H Cam também pode aparecer como opção " +
                "quando outras aplicações pedirem uma imagem."
            )
            .setPositiveButton("Entendi", null)
            .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
            .setTitle("Sobre o J3H Cam")
            .setMessage(
                "J3H Cam\n\n" +
                "Aplicação para selecionar e visualizar fotografias.\n\n" +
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

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            canvas.drawColor(black);

            float centerX = getWidth() / 2;
            float centerY = getHeight() / 2;

            paint.setColor(gold);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5);

            canvas.drawCircle(
                centerX, centerY - 20, 55, paint
            );

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);

            paint.setTextSize(30);
            canvas.drawText(
                "J3H", centerX, centerY - 10, paint
            );

            paint.setTextSize(19);
            canvas.drawText(
                "CAM", centerX, centerY + 25, paint
            );

            paint.setTextSize(15);
            canvas.drawText(
                "J3H CAM", centerX, getHeight() - 15, paint
            );
        }
    }
                     }
