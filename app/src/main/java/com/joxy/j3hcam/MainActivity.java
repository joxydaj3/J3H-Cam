package com.joxy.j3hcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.Settings;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.View;
import android.view.Gravity;
import android.widget.*;

import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {

    private final int gold = 0xFFD4AF37;
    private final int black = 0xFF101010;
    private final int white = 0xFFFFFFFF;

    private static final int PICK_IMAGE = 200;

    private LinearLayout layout;

    private boolean requestMode;
    private String requestAction;
    private Uri outputUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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

        ScrollView scroll = new ScrollView(this);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 20, 20, 25);
        layout.setBackgroundColor(black);

        scroll.addView(layout);
        setContentView(scroll);
    }

    private TextView text(String value, int size) {

        TextView t = new TextView(this);

        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(white);
        t.setGravity(Gravity.CENTER);
        t.setPadding(8, 12, 8, 12);

        return t;
    }

    private Button button(String value) {

        Button b = new Button(this);

        b.setText(value);
        b.setTextColor(black);
        b.setTextSize(14);
        b.setBackgroundColor(gold);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, -2);

        p.setMargins(0, 7, 0, 7);

        b.setLayoutParams(p);

        return b;
    }

    private void showHome() {

        prepareScreen();

        int icon = getResources().getIdentifier(
            "ic_launcher",
            "drawable",
            getPackageName()
        );

        if (icon != 0) {

            ImageView logo = new ImageView(this);

            logo.setImageResource(icon);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);

            layout.addView(
                logo,
                new LinearLayout.LayoutParams(-1, 190)
            );
        }

        layout.addView(
            text("J3H CAM SYSTEM ENGINE", 23)
        );

        layout.addView(
            text("Advanced Camera Integration", 14)
        );

        Button camera = button("ABRIR J3H CAM");
        Button gallery = button("SELECIONAR FOTOGRAFIAS");
        Button integration = button("MOTOR DE INTEGRACAO");
        Button settings = button("CONFIGURAR APLICACAO");
        Button share = button("PARTILHAR J3H CAM");
        Button help = button("COMO UTILIZAR");
        Button about = button("SOBRE J3H CAM");

        layout.addView(camera);
        layout.addView(gallery);
        layout.addView(integration);
        layout.addView(settings);
        layout.addView(share);
        layout.addView(help);
        layout.addView(about);

        camera.setOnClickListener(v -> openPhoneGallery());

        gallery.setOnClickListener(v -> openPhoneGallery());

        integration.setOnClickListener(v -> showIntegration());

        settings.setOnClickListener(v -> openDefaultSettings());

        share.setOnClickListener(v -> shareApp());

        help.setOnClickListener(v -> showHelp());

        about.setOnClickListener(v -> showAbout());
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

            try {

                Intent fallback = new Intent(
                    Intent.ACTION_GET_CONTENT
                );

                fallback.setType("image/*");

                startActivityForResult(
                    fallback,
                    PICK_IMAGE
                );

            } catch (Exception error) {

                Toast.makeText(
                    this,
                    "Não foi possível abrir a galeria.",
                    Toast.LENGTH_LONG
                ).show();

                if (requestMode) {
                    setResult(RESULT_CANCELED);
                    finish();
                }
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
            requestCode,
            resultCode,
            data
        );

        if (requestCode != PICK_IMAGE) {
            return;
        }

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

    private void returnPhoto(Uri photo) {

        if (MediaStore.ACTION_IMAGE_CAPTURE.equals(requestAction)) {

            if (outputUri != null) {

                if (copyPhoto(photo, outputUri)) {

                    setResult(RESULT_OK);

                } else {

                    setResult(RESULT_CANCELED);
                }

            } else {

                Bitmap thumbnail = createThumbnail(photo);

                if (thumbnail != null) {

                    Intent result = new Intent();

                    result.putExtra("data", thumbnail);

                    result.setDataAndType(
                        photo,
                        "image/*"
                    );

                    result.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );

                    setResult(RESULT_OK, result);

                } else {

                    setResult(RESULT_CANCELED);
                }
            }

        } else {

            Intent result = new Intent();

            result.setDataAndType(
                photo,
                "image/*"
            );

            result.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            setResult(RESULT_OK, result);
        }

        finish();
    }

    private Bitmap createThumbnail(Uri uri) {

        InputStream input = null;

        try {

            input = getContentResolver().openInputStream(uri);

            BitmapFactory.Options options =
                new BitmapFactory.Options();

            options.inSampleSize = 4;

            return BitmapFactory.decodeStream(
                input,
                null,
                options
            );

        } catch (Exception e) {

            return null;

        } finally {

            try {
                if (input != null) input.close();
            } catch (Exception e) {
            }
        }
    }

    private boolean copyPhoto(
        Uri source,
        Uri destination
    ) {

        InputStream input = null;
        OutputStream output = null;

        try {

            input = getContentResolver().openInputStream(source);

            output = getContentResolver().openOutputStream(
                destination
            );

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

        layout.addView(
            text("FOTOGRAFIA SELECIONADA", 20)
        );

        ImageView image = new ImageView(this);

        image.setImageURI(photo);

        image.setScaleType(
            ImageView.ScaleType.FIT_CENTER
        );

        layout.addView(
            image,
            new LinearLayout.LayoutParams(-1, 0, 1)
        );

        Button back = button("VOLTAR AO INICIO");

        layout.addView(back);

        back.setOnClickListener(v -> showHome());
    }

    private void showIntegration() {

        prepareScreen();

        layout.addView(
            text("J3H INTEGRATION ENGINE", 22)
        );

        layout.addView(
            text(
                "ESTADO DO SISTEMA\n\n" +
                "Aplicação instalada: SIM\n\n" +
                "Seletor de fotografias: DISPONÍVEL\n\n" +
                "Integração GET_CONTENT: REGISTADA\n\n" +
                "Integração PICK: REGISTADA\n\n" +
                "Integração IMAGE_CAPTURE: REGISTADA\n\n" +
                "Privilégios ROOT: NÃO DISPONÍVEIS\n\n" +
                "Integração profunda do sistema: NÃO ATIVADA\n\n" +
                "Câmara predefinida: VERIFICAR NAS DEFINIÇÕES\n\n" +
                "O Android permite que aplicações compatíveis " +
                "selecionem o J3H Cam como opção.",
                15
            )
        );

        Button settings = button("VER APLICACOES PREDEFINIDAS");

        Button back = button("VOLTAR");

        layout.addView(settings);
        layout.addView(back);

        settings.setOnClickListener(v -> openDefaultSettings());

        back.setOnClickListener(v -> showHome());
    }

    private void openDefaultSettings() {

        try {

            Intent intent = new Intent(
                Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS
            );

            startActivity(intent);

        } catch (Exception e) {

            try {

                startActivity(
                    new Intent(Settings.ACTION_SETTINGS)
                );

            } catch (Exception error) {

                Toast.makeText(
                    this,
                    "Definições indisponíveis.",
                    Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private void shareApp() {

        Intent intent = new Intent(Intent.ACTION_SEND);

        intent.setType("text/plain");

        intent.putExtra(
            Intent.EXTRA_TEXT,
            "Conhece o J3H Cam!\n\n" +
            "Uma aplicação de integração e seleção de fotografias.\n\n" +
            "https://github.com/joxydaj3/J3H-Cam"
        );

        startActivity(
            Intent.createChooser(
                intent,
                "Partilhar J3H Cam"
            )
        );
    }

    private void showHelp() {

        new AlertDialog.Builder(this)

            .setTitle("COMO UTILIZAR J3H CAM")

            .setMessage(
                "J3H CAM SYSTEM ENGINE\n\n" +

                "1. Abra o J3H Cam.\n\n" +

                "2. Selecione fotografias para visualizar.\n\n" +

                "3. Quando outra aplicação pedir uma imagem, " +
                "o J3H Cam poderá aparecer como opção.\n\n" +

                "4. Consulte o Motor de Integração para " +
                "verificar as integrações disponíveis.\n\n" +

                "IMPORTANTE:\n\n" +

                "O Android permite integração através dos " +
                "pedidos normais de fotografias e câmara.\n\n" +

                "Aplicações que utilizam diretamente a sua " +
                "própria câmara podem não aceitar esta integração."
            )

            .setPositiveButton("ENTENDI", null)

            .show();
    }

    private void showAbout() {

        new AlertDialog.Builder(this)

            .setTitle("SOBRE J3H CAM")

            .setMessage(
                "J3H CAM SYSTEM ENGINE 2.0\n\n" +

                "Desenvolvido por Joxy Da J3.\n\n" +

                "Projeto de integração de câmara e fotografias " +
                "para Android.\n\n" +

                "Objetivo: permitir que o maior número possível " +
                "de aplicações compatíveis utilize o J3H Cam.\n\n" +

                "Identidade: J3H CAM.\n" +

                "Motor: J3H System Engine."
            )

            .setPositiveButton("FECHAR", null)

            .show();
    }
                       }
