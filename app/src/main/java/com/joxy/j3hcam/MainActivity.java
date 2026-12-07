package com.joxy.j3hcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.Manifest;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Camera;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@SuppressWarnings("deprecation")
public class MainActivity extends Activity
        implements SurfaceHolder.Callback, Camera.PictureCallback {

    private static final int REQ_PICK_IMAGE = 200;
    private static final int REQ_PERMISSIONS = 201;

    private static final int GOLD = 0xFFD4AF37;
    private static final int BLACK = 0xFF101010;
    private static final int WHITE = 0xFFFFFFFF;

    private LinearLayout root;
    private SurfaceView surfaceView;
    private SurfaceHolder surfaceHolder;
    private Camera camera;

    private boolean captureRequest;
    private boolean pickerRequest;
    private boolean cameraScreen;
    private boolean takingPicture;
    private boolean flashEnabled;

    private Uri outputUri;
    private int cameraId = -1;

    private TextView statusText;
    private Button flashButton;
    private Button switchButton;
    private Button shutterButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        String action = getIntent() != null
                ? getIntent().getAction() : null;

        captureRequest =
                MediaStore.ACTION_IMAGE_CAPTURE.equals(action);

        pickerRequest =
                Intent.ACTION_GET_CONTENT.equals(action)
                || Intent.ACTION_PICK.equals(action);

        if (captureRequest) {
            outputUri = getIntent().getParcelableExtra(
                    MediaStore.EXTRA_OUTPUT);

            requestCameraPermissionAndOpen();

        } else if (pickerRequest) {
            openGallery();

        } else {
            showHome();
        }
    }

    private void requestCameraPermissionAndOpen() {

        if (Build.VERSION.SDK_INT < 23) {
            showCamera();
            return;
        }

        boolean needsStorage =
                !captureRequest || outputUri == null;

        boolean cameraGranted =
                checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;

        boolean storageGranted =
                !needsStorage ||
                checkSelfPermission(
                        Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;

        if (cameraGranted && storageGranted) {
            showCamera();
            return;
        }

        java.util.ArrayList<String> missing =
                new java.util.ArrayList<>();

        if (!cameraGranted) {
            missing.add(Manifest.permission.CAMERA);
        }

        if (needsStorage && !storageGranted) {
            missing.add(
                    Manifest.permission.WRITE_EXTERNAL_STORAGE);
        }

        requestPermissions(
                missing.toArray(new String[0]),
                REQ_PERMISSIONS);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] results) {

        super.onRequestPermissionsResult(
                requestCode, permissions, results);

        if (requestCode == REQ_PERMISSIONS) {

            boolean cameraGranted =
                    checkSelfPermission(Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED;

            boolean needsStorage =
                    !captureRequest || outputUri == null;

            boolean storageGranted =
                    !needsStorage ||
                    checkSelfPermission(
                            Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;

            if (cameraGranted && storageGranted) {
                showCamera();
            } else {
                Toast.makeText(
                        this,
                        "Permissões necessárias não foram concedidas.",
                        Toast.LENGTH_LONG
                ).show();

                cancelRequestIfNeeded();
            }
        }
    }

    private void prepareRoot() {

        ScrollView scroll = new ScrollView(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 18, 18, 22);
        root.setBackgroundColor(BLACK);

        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView makeText(String value, int size) {

        TextView text = new TextView(this);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(WHITE);
        text.setGravity(Gravity.CENTER);
        text.setPadding(8, 12, 8, 12);

        return text;
    }

    private Button makeButton(String value) {

        Button button = new Button(this);

        button.setText(value);
        button.setTextColor(BLACK);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setBackgroundColor(GOLD);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        params.setMargins(4, 5, 4, 5);
        button.setLayoutParams(params);

        return button;
    }

    private void showHome() {

        cameraScreen = false;
        releaseCamera();
        prepareRoot();

        int icon = getResources().getIdentifier(
                "ic_launcher",
                "drawable",
                getPackageName());

        if (icon != 0) {

            ImageView logo = new ImageView(this);

            logo.setImageResource(icon);
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);

            root.addView(
                    logo,
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            175));
        }

        root.addView(makeText("J3H CAM 4.0", 25));
        root.addView(makeText(
                "CAMERA • GALERIA • INTEGRAÇÃO",
                14));

        Button cameraButton =
                makeButton("ABRIR CÂMERA J3H");

        Button galleryButton =
                makeButton("ESCOLHER FOTOGRAFIA DO DISPOSITIVO");

        Button integrationButton =
                makeButton("ESTADO DA INTEGRAÇÃO");

        Button shareButton =
                makeButton("PARTILHAR J3H CAM");

        Button helpButton =
                makeButton("AJUDA");

        root.addView(cameraButton);
        root.addView(galleryButton);
        root.addView(integrationButton);
        root.addView(shareButton);
        root.addView(helpButton);

        cameraButton.setOnClickListener(
                v -> requestCameraPermissionAndOpen());

        galleryButton.setOnClickListener(
                v -> openGallery());

        integrationButton.setOnClickListener(
                v -> showIntegration());

        shareButton.setOnClickListener(
                v -> shareApp());

        helpButton.setOnClickListener(
                v -> showHelp());
    }

    private void showCamera() {

        cameraScreen = true;
        takingPicture = false;

        releaseCamera();

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundColor(BLACK);

        TextView title =
                makeText("J3H CAM • CAPTURA", 18);

        screen.addView(
                title,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        48));

        statusText =
                makeText("A preparar câmera...", 12);

        screen.addView(
                statusText,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        34));

        surfaceView = new SurfaceView(this);
        surfaceHolder = surfaceView.getHolder();

        surfaceHolder.addCallback(this);

        screen.addView(
                surfaceView,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1f));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(3, 5, 3, 5);

        flashButton = smallButton("FLASH");
        switchButton = smallButton("TROCAR");
        shutterButton = smallButton("FOTOGRAFAR");

        Button galleryButton = smallButton("GALERIA");

        controls.addView(
                flashButton,
                new LinearLayout.LayoutParams(0, 54, 1));

        controls.addView(
                switchButton,
                new LinearLayout.LayoutParams(0, 54, 1));

        controls.addView(
                shutterButton,
                new LinearLayout.LayoutParams(0, 64, 1.35f));

        controls.addView(
                galleryButton,
                new LinearLayout.LayoutParams(0, 54, 1));

        screen.addView(controls);

        setContentView(screen);

        flashButton.setOnClickListener(v -> toggleFlash());
        switchButton.setOnClickListener(v -> switchCamera());
        shutterButton.setOnClickListener(v -> takePhoto());
        galleryButton.setOnClickListener(v -> openGallery());
    }

    private Button smallButton(String label) {

        Button button = new Button(this);

        button.setText(label);
        button.setTextSize(10);
        button.setAllCaps(false);
        button.setTextColor(BLACK);
        button.setBackgroundColor(GOLD);

        return button;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        openCamera();
    }

    @Override
    public void surfaceChanged(
            SurfaceHolder holder,
            int format,
            int width,
            int height) {

        if (camera == null) {
            openCamera();
            return;
        }

        try {
            camera.stopPreview();
        } catch (Exception ignored) {
        }

        try {
            camera.setPreviewDisplay(holder);
            camera.startPreview();
        } catch (Exception e) {
            showCameraError(
                    "Não foi possível iniciar a pré-visualização.");
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        releaseCamera();
    }

    private void openCamera() {

        if (!cameraScreen ||
                surfaceHolder == null ||
                camera != null) {
            return;
        }

        try {

            int count = Camera.getNumberOfCameras();

            if (count <= 0) {
                showCameraError(
                        "Este dispositivo não tem câmera disponível.");
                return;
            }

            if (cameraId < 0 || cameraId >= count) {
                cameraId = findBackCamera();

                if (cameraId < 0) {
                    cameraId = 0;
                }
            }

            camera = Camera.open(cameraId);

            Camera.Parameters params =
                    camera.getParameters();

            List<String> focusModes =
                    params.getSupportedFocusModes();

            if (focusModes != null) {

                if (focusModes.contains(
                        Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {

                    params.setFocusMode(
                            Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);

                } else if (focusModes.contains(
                        Camera.Parameters.FOCUS_MODE_AUTO)) {

                    params.setFocusMode(
                            Camera.Parameters.FOCUS_MODE_AUTO);
                }
            }

            List<String> flashModes =
                    params.getSupportedFlashModes();

            if (flashModes == null ||
                    !flashModes.contains(
                            Camera.Parameters.FLASH_MODE_TORCH)) {

                flashEnabled = false;
            }

            applyFlash(params);

            params.setRotation(getJpegRotation(cameraId));

            camera.setParameters(params);

            camera.setDisplayOrientation(
                    getDisplayOrientation(cameraId));

            camera.setPreviewDisplay(surfaceHolder);
            camera.startPreview();

            if (statusText != null) {
                statusText.setText("CÂMERA PRONTA");
            }

            updateFlashButton();

        } catch (Exception e) {

            releaseCamera();

            showCameraError(
                    "Falha ao abrir a câmera. Verifique a permissão.");
        }
    }

    private int findBackCamera() {

        Camera.CameraInfo info =
                new Camera.CameraInfo();

        for (int i = 0; i < Camera.getNumberOfCameras(); i++) {

            Camera.getCameraInfo(i, info);

            if (info.facing ==
                    Camera.CameraInfo.CAMERA_FACING_BACK) {
                return i;
            }
        }

        return -1;
    }

    private int getDisplayDegrees() {

        int rotation =
                getWindowManager().getDefaultDisplay().getRotation();

        if (rotation == Surface.ROTATION_90) return 90;
        if (rotation == Surface.ROTATION_180) return 180;
        if (rotation == Surface.ROTATION_270) return 270;

        return 0;
    }

    private int getDisplayOrientation(int id) {

        Camera.CameraInfo info =
                new Camera.CameraInfo();

        Camera.getCameraInfo(id, info);

        int degrees = getDisplayDegrees();
        int result;

        if (info.facing ==
                Camera.CameraInfo.CAMERA_FACING_FRONT) {

            result = (info.orientation + degrees) % 360;
            result = (360 - result) % 360;

        } else {

            result =
                    (info.orientation - degrees + 360) % 360;
        }

        return result;
    }

    private int getJpegRotation(int id) {

        Camera.CameraInfo info =
                new Camera.CameraInfo();

        Camera.getCameraInfo(id, info);

        int degrees = getDisplayDegrees();

        if (info.facing ==
                Camera.CameraInfo.CAMERA_FACING_FRONT) {

            return (info.orientation - degrees + 360) % 360;
        }

        return (info.orientation + degrees) % 360;
    }

    private void applyFlash(Camera.Parameters params) {

        List<String> modes =
                params.getSupportedFlashModes();

        if (modes == null) return;

        if (flashEnabled &&
                modes.contains(Camera.Parameters.FLASH_MODE_TORCH)) {

            params.setFlashMode(
                    Camera.Parameters.FLASH_MODE_TORCH);

        } else if (modes.contains(
                Camera.Parameters.FLASH_MODE_OFF)) {

            params.setFlashMode(
                    Camera.Parameters.FLASH_MODE_OFF);
        }
    }

    private void toggleFlash() {

        if (camera == null) return;

        try {

            Camera.Parameters params =
                    camera.getParameters();

            List<String> modes =
                    params.getSupportedFlashModes();

            if (modes == null ||
                    !modes.contains(
                            Camera.Parameters.FLASH_MODE_TORCH)) {

                Toast.makeText(
                        this,
                        "Flash não disponível nesta câmera.",
                        Toast.LENGTH_SHORT).show();

                return;
            }

            flashEnabled = !flashEnabled;

            applyFlash(params);
            camera.setParameters(params);

            updateFlashButton();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Não foi possível alterar o flash.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void updateFlashButton() {

        if (flashButton != null) {
            flashButton.setText(
                    flashEnabled ? "FLASH ON" : "FLASH OFF");
        }
    }

    private void switchCamera() {

        int count = Camera.getNumberOfCameras();

        if (count < 2) {

            Toast.makeText(
                    this,
                    "Não existe outra câmera.",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        releaseCamera();

        cameraId = (cameraId == 0) ? 1 : 0;

        flashEnabled = false;

        openCamera();
    }

    private void takePhoto() {

        if (camera == null || takingPicture) return;

        try {

            takingPicture = true;

            if (shutterButton != null) {
                shutterButton.setEnabled(false);
            }

            camera.takePicture(null, null, this);

        } catch (Exception e) {

            takingPicture = false;

            if (shutterButton != null) {
                shutterButton.setEnabled(true);
            }

            Toast.makeText(
                    this,
                    "Falha ao fotografar. Tente novamente.",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onPictureTaken(byte[] data, Camera source) {

        if (data == null || data.length == 0) {

            takingPicture = false;
            finishOrRestartPreview();

            return;
        }

        if (captureRequest) {

            boolean saved;

            if (outputUri != null) {

                saved = writeBytesToUri(data, outputUri);

                if (saved) {
                    setResult(RESULT_OK);
                } else {

                    setResult(RESULT_CANCELED);

                    Toast.makeText(
                            this,
                            "Não foi possível gravar no destino enviado pelo mBCCS.",
                            Toast.LENGTH_LONG).show();
                }

            } else {

                Uri savedUri = saveToGallery(data);

                if (savedUri != null) {

                    Intent result = new Intent();

                    result.setDataAndType(
                            savedUri,
                            "image/jpeg");

                    result.addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);

                    result.setClipData(
                            ClipData.newUri(
                                    getContentResolver(),
                                    "J3H Cam photo",
                                    savedUri));

                    Bitmap thumb = makeThumbnail(data);

                    if (thumb != null) {
                        result.putExtra("data", thumb);
                    }

                    setResult(RESULT_OK, result);

                } else {
                    setResult(RESULT_CANCELED);
                }
            }

            finish();
            return;
        }

        Uri savedUri = saveToGallery(data);

        releaseCamera();
        cameraScreen = false;

        if (savedUri != null) {
            showSavedPhoto(savedUri);
        } else {

            showHome();

            Toast.makeText(
                    this,
                    "Não foi possível guardar a fotografia.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void finishOrRestartPreview() {

        if (captureRequest) {

            cancelRequestIfNeeded();

        } else {

            takingPicture = false;

            if (camera != null) {
                try {
                    camera.startPreview();
                } catch (Exception ignored) {
                }
            }

            if (shutterButton != null) {
                shutterButton.setEnabled(true);
            }
        }
    }

    private boolean writeBytesToUri(
            byte[] bytes,
            Uri destination) {

        OutputStream out = null;

        try {

            out = getContentResolver().openOutputStream(
                    destination,
                    "w");

            if (out == null) return false;

            out.write(bytes);
            out.flush();

            return true;

        } catch (Exception e) {

            return false;

        } finally {

            try {
                if (out != null) out.close();
            } catch (Exception ignored) {
            }
        }
    }

    private Uri saveToGallery(byte[] bytes) {

        Uri uri = null;
        OutputStream out = null;

        try {

            String stamp =
                    new SimpleDateFormat(
                            "yyyyMMdd_HHmmss",
                            Locale.US).format(new Date());

            ContentValues values = new ContentValues();

            values.put(
                    MediaStore.Images.Media.TITLE,
                    "J3H_" + stamp);

            values.put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    "J3H_" + stamp + ".jpg");

            values.put(
                    MediaStore.Images.Media.MIME_TYPE,
                    "image/jpeg");

            values.put(
                    MediaStore.Images.Media.DATE_ADDED,
                    System.currentTimeMillis() / 1000L);

            if (Build.VERSION.SDK_INT >= 29) {

                values.put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/J3H Cam");
            }

            uri = getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values);

            if (uri == null) return null;

            out = getContentResolver().openOutputStream(uri);

            if (out == null) return null;

            out.write(bytes);
            out.flush();

            return uri;

        } catch (Exception e) {

            if (uri != null) {
                try {
                    getContentResolver().delete(uri, null, null);
                } catch (Exception ignored) {
                }
            }

            return null;

        } finally {

            try {
                if (out != null) out.close();
            } catch (Exception ignored) {
            }
        }
    }

    private Bitmap makeThumbnail(byte[] bytes) {

        BitmapFactory.Options options =
                new BitmapFactory.Options();

        options.inSampleSize = 4;

        return BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.length,
                options);
    }

    private void openGallery() {

        try {

            Intent intent =
                    new Intent(Intent.ACTION_OPEN_DOCUMENT);

            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");

            startActivityForResult(
                    intent,
                    REQ_PICK_IMAGE);

        } catch (Exception e) {

            try {

                Intent fallback =
                        new Intent(Intent.ACTION_GET_CONTENT);

                fallback.setType("image/*");

                startActivityForResult(
                        fallback,
                        REQ_PICK_IMAGE);

            } catch (Exception ex) {

                Toast.makeText(
                        this,
                        "Não foi possível abrir a galeria do dispositivo.",
                        Toast.LENGTH_LONG).show();

                cancelRequestIfNeeded();
            }
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data);

        if (requestCode != REQ_PICK_IMAGE) return;

        if (resultCode == RESULT_OK &&
                data != null &&
                data.getData() != null) {

            Uri selected = data.getData();

            if (captureRequest) {

                if (outputUri != null) {

                    if (copyUri(selected, outputUri)) {
                        setResult(RESULT_OK);
                    } else {

                        setResult(RESULT_CANCELED);

                        Toast.makeText(
                                this,
                                "Não foi possível copiar a fotografia para o mBCCS.",
                                Toast.LENGTH_LONG).show();
                    }

                    finish();

                } else {

                    Intent result = new Intent();

                    result.setDataAndType(
                            selected,
                            "image/*");

                    result.addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);

                    result.setClipData(
                            ClipData.newUri(
                                    getContentResolver(),
                                    "J3H Cam selection",
                                    selected));

                    setResult(RESULT_OK, result);
                    finish();
                }

            } else if (pickerRequest) {

                Intent result = new Intent();

                result.setDataAndType(
                        selected,
                        "image/*");

                result.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);

                result.setClipData(
                        ClipData.newUri(
                                getContentResolver(),
                                "J3H Cam selection",
                                selected));

                setResult(RESULT_OK, result);
                finish();

            } else {

                showSavedPhoto(selected);
            }

        } else {

            if (captureRequest || pickerRequest) {

                cancelRequestIfNeeded();

            } else if (cameraScreen &&
                    surfaceHolder != null &&
                    surfaceHolder.getSurface().isValid()) {

                openCamera();

            } else {

                showHome();
            }
        }
    }

    private boolean copyUri(
            Uri source,
            Uri destination) {

        InputStream in = null;
        OutputStream out = null;

        try {

            in = getContentResolver().openInputStream(source);

            out = getContentResolver().openOutputStream(
                    destination,
                    "w");

            if (in == null || out == null) return false;

            byte[] buffer = new byte[16384];

            int count;

            while ((count = in.read(buffer)) != -1) {
                out.write(buffer, 0, count);
            }

            out.flush();

            return true;

        } catch (Exception e) {

            return false;

        } finally {

            try {
                if (in != null) in.close();
            } catch (Exception ignored) {
            }

            try {
                if (out != null) out.close();
            } catch (Exception ignored) {
            }
        }
    }

    private void showSavedPhoto(Uri uri) {

        cameraScreen = false;

        releaseCamera();
        prepareRoot();

        root.addView(
                makeText("FOTOGRAFIA DISPONÍVEL", 20));

        ImageView image = new ImageView(this);

        image.setImageURI(uri);
        image.setAdjustViewBounds(true);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);

        root.addView(
                image,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1f));

        Button back =
                makeButton("VOLTAR AO INÍCIO");

        root.addView(back);

        back.setOnClickListener(v -> showHome());
    }

    private void showCameraError(String message) {

        if (statusText != null) {
            statusText.setText(message);
        }

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG).show();
    }

    private void cancelRequestIfNeeded() {

        if (captureRequest || pickerRequest) {

            setResult(RESULT_CANCELED);
            finish();
        }
    }

    private void releaseCamera() {

        if (camera != null) {

            try {
                camera.stopPreview();
            } catch (Exception ignored) {
            }

            try {
                camera.setPreviewCallback(null);
            } catch (Exception ignored) {
            }

            try {
                camera.release();
            } catch (Exception ignored) {
            }

            camera = null;
        }
    }

    private void showIntegration() {

        prepareRoot();

        root.addView(
                makeText("J3H INTEGRATION ENGINE 4.0", 21));

        root.addView(
                makeText(
                        "IMAGE_CAPTURE: SUPORTADO\n\n" +
                        "EXTRA_OUTPUT: GRAVA DIRETAMENTE NO DESTINO DA OUTRA APLICAÇÃO\n\n" +
                        "GALERIA: PODE ENVIAR UMA FOTOGRAFIA JÁ GUARDADA\n\n" +
                        "GET_CONTENT / PICK: SUPORTADOS\n\n" +
                        "ROOT: NÃO NECESSÁRIO\n\n" +
                        "O ANDROID AINDA EXIGE QUE O UTILIZADOR ESCOLHA O J3H CAM QUANDO EXISTIREM OUTRAS APLICAÇÕES DE CÂMERA.",
                        14));

        Button back = makeButton("VOLTAR");

        root.addView(back);

        back.setOnClickListener(v -> showHome());
    }

    private void showHelp() {

        new AlertDialog.Builder(this)
                .setTitle("COMO UTILIZAR")
                .setMessage(
                        "1. Abra o J3H Cam para fotografar ou escolher uma imagem guardada.\n\n" +
                        "2. Quando o mBCCS pedir uma fotografia, escolha J3H Cam na lista de aplicações.\n\n" +
                        "3. No J3H Cam, fotografe ou toque em GALERIA para escolher uma imagem existente.\n\n" +
                        "4. A imagem será gravada no endereço que o mBCCS forneceu. O mBCCS continua a fazer o recorte, OCR e envio.\n\n" +
                        "IMPORTANTE: o J3H Cam não consegue obrigar o Android ou o mBCCS a escolhê-lo. A escolha depende das opções de aplicações e permissões do Android.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void shareApp() {

        Intent send = new Intent(Intent.ACTION_SEND);

        send.setType("text/plain");

        send.putExtra(
                Intent.EXTRA_TEXT,
                "J3H Cam 4.0\nhttps://github.com/joxydaj3/J3H-Cam");

        startActivity(
                Intent.createChooser(
                        send,
                        "Partilhar J3H Cam"));
    }

    @Override
    protected void onPause() {

        super.onPause();

        releaseCamera();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (cameraScreen &&
                surfaceHolder != null &&
                surfaceHolder.getSurface() != null &&
                surfaceHolder.getSurface().isValid()) {

            openCamera();
        }
    }

    @Override
    protected void onDestroy() {

        releaseCamera();

        super.onDestroy();
    }
}
