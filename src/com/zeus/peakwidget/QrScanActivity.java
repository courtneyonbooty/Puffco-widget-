package com.zeus.peakwidget;

import android.app.Activity;
import android.content.Intent;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import com.google.zxing.PlanarYUVLuminanceSource;
import java.nio.ByteBuffer;
import java.util.Arrays;

public final class QrScanActivity extends Activity {
    private CameraDevice camera;
    private boolean done;
    private int generation;
    private long last;
    private boolean opening;
    private ImageReader reader;
    private boolean running;
    private CameraCaptureSession session;
    private TextureView texture;
    private HandlerThread thread;
    private Handler worker;

    public void close() {
        this.generation++;
        this.opening = false;
        if (this.session != null) {
            this.session.close();
            this.session = null;
        }
        if (this.camera != null) {
            this.camera.close();
            this.camera = null;
        }
        if (this.reader != null) {
            this.reader.close();
            this.reader = null;
        }
        if (this.thread != null) {
            this.thread.quitSafely();
            this.thread = null;
        }
    }

    public void failed() {
        runOnUiThread(new Runnable() {
            @Override
            public final void run() {
                QrScanActivity.this.m142lambda$failed$3$comzeuspeakwidgetQrScanActivity();
            }
        });
    }

    public void open() {
        String str;
        if (this.running && !this.done && this.camera == null && !this.opening && checkSelfPermission("android.permission.CAMERA") == 0) {
            this.opening = true;
            final int i = this.generation + 1;
            this.generation = i;
            try {
                CameraManager cameraManager = (CameraManager) getSystemService(CameraManager.class);
                String[] cameraIdList = cameraManager.getCameraIdList();
                int length = cameraIdList.length;
                int i2 = 0;
                while (true) {
                    if (i2 >= length) {
                        str = null;
                        break;
                    }
                    str = cameraIdList[i2];
                    Integer num = (Integer) cameraManager.getCameraCharacteristics(str).get(CameraCharacteristics.LENS_FACING);
                    if (num != null && num.intValue() == 1) {
                        break;
                    } else {
                        i2++;
                    }
                }
                if (str == null) {
                    throw new IllegalStateException("No rear camera");
                }
                this.thread = new HandlerThread("curve-qr");
                this.thread.start();
                this.worker = new Handler(this.thread.getLooper());
                this.reader = ImageReader.newInstance(640, 480, 35, 2);
                this.reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                    @Override
                    public final void onImageAvailable(ImageReader imageReader) {
                        QrScanActivity.this.m145lambda$open$2$comzeuspeakwidgetQrScanActivity(imageReader);
                    }
                }, this.worker);
                cameraManager.openCamera(str, new CameraDevice.StateCallback() {
                    @Override
                    public void onDisconnected(CameraDevice cameraDevice) {
                        cameraDevice.close();
                        QrScanActivity.this.camera = null;
                    }

                    @Override
                    public void onError(CameraDevice cameraDevice, int i3) {
                        cameraDevice.close();
                        QrScanActivity.this.camera = null;
                        QrScanActivity.this.failed();
                    }

                    @Override
                    public void onOpened(CameraDevice cameraDevice) {
                        QrScanActivity.this.opening = false;
                        if (!QrScanActivity.this.running || i != QrScanActivity.this.generation) {
                            cameraDevice.close();
                            return;
                        }
                        QrScanActivity.this.camera = cameraDevice;
                        try {
                            SurfaceTexture surfaceTexture = QrScanActivity.this.texture.getSurfaceTexture();
                            surfaceTexture.setDefaultBufferSize(640, 480);
                            final Surface surface = new Surface(surfaceTexture);
                            QrScanActivity.this.camera.createCaptureSession(Arrays.asList(surface, QrScanActivity.this.reader.getSurface()), new CameraCaptureSession.StateCallback() {
                                @Override
                                public void onConfigureFailed(CameraCaptureSession cameraCaptureSession) {
                                    QrScanActivity.this.failed();
                                }

                                @Override
                                public void onConfigured(CameraCaptureSession cameraCaptureSession) {
                                    if (QrScanActivity.this.running) {
                                        QrScanActivity.this.session = cameraCaptureSession;
                                        try {
                                            CaptureRequest.Builder builderCreateCaptureRequest = QrScanActivity.this.camera.createCaptureRequest(1);
                                            builderCreateCaptureRequest.addTarget(surface);
                                            builderCreateCaptureRequest.addTarget(QrScanActivity.this.reader.getSurface());
                                            builderCreateCaptureRequest.set(CaptureRequest.CONTROL_AF_MODE, 4);
                                            cameraCaptureSession.setRepeatingRequest(builderCreateCaptureRequest.build(), null, QrScanActivity.this.worker);
                                        } catch (Exception e) {
                                            QrScanActivity.this.failed();
                                        }
                                    }
                                }
                            }, QrScanActivity.this.worker);
                        } catch (Exception e) {
                            QrScanActivity.this.failed();
                        }
                    }
                }, this.worker);
            } catch (Exception e) {
                failed();
            }
        }
    }

    void m142lambda$failed$3$comzeuspeakwidgetQrScanActivity() {
        Toast.makeText(this, "Camera scan unavailable. Import a QR image instead.", 1).show();
        finish();
    }

    void m143lambda$onCreate$0$comzeuspeakwidgetQrScanActivity(View view) {
        finish();
    }

    void m144lambda$open$1$comzeuspeakwidgetQrScanActivity(String str) {
        setResult(-1, new Intent().putExtra("curve", str));
        finish();
    }

    void m145lambda$open$2$comzeuspeakwidgetQrScanActivity(ImageReader imageReader) {
        try {
            Image imageAcquireLatestImage = imageReader.acquireLatestImage();
            if (imageAcquireLatestImage != null) {
                try {
                    if (!this.done && SystemClock.elapsedRealtime() - this.last >= 500) {
                        this.last = SystemClock.elapsedRealtime();
                        Image.Plane plane = imageAcquireLatestImage.getPlanes()[0];
                        ByteBuffer buffer = plane.getBuffer();
                        int width = imageAcquireLatestImage.getWidth();
                        int height = imageAcquireLatestImage.getHeight();
                        int rowStride = plane.getRowStride();
                        int pixelStride = plane.getPixelStride();
                        byte[] bArr = new byte[width * height];
                        for (int i = 0; i < height; i++) {
                            for (int i2 = 0; i2 < width; i2++) {
                                bArr[(i * width) + i2] = buffer.get((i * rowStride) + (i2 * pixelStride));
                            }
                        }
                        try {
                            final String strDecode = CurveQr.decode(new PlanarYUVLuminanceSource(bArr, width, height, 0, 0, width, height, false));
                            this.done = true;
                            runOnUiThread(new Runnable() {
                                @Override
                                public final void run() {
                                    QrScanActivity.this.m144lambda$open$1$comzeuspeakwidgetQrScanActivity(strDecode);
                                }
                            });
                        } catch (Exception e) {
                        }
                        if (imageAcquireLatestImage != null) {
                            imageAcquireLatestImage.close();
                            return;
                        }
                        return;
                    }
                } finally {
                }
            }
            if (imageAcquireLatestImage != null) {
                imageAcquireLatestImage.close();
            }
        } catch (Exception e2) {
        }
    }

    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setPadding(24, 64, 24, 40);
        linearLayoutColumn.setBackgroundColor(Ui.colors(this).bg);
        linearLayoutColumn.addView(Ui.text(this, "Scan a Puffco+ curve QR", 22, Ui.colors(this).ink));
        this.texture = new TextureView(this);
        linearLayoutColumn.addView(this.texture, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        Button button = Ui.button(this, "Cancel", false);
        linearLayoutColumn.addView(button);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                QrScanActivity.this.m143lambda$onCreate$0$comzeuspeakwidgetQrScanActivity(view);
            }
        });
        setContentView(linearLayoutColumn);
        this.texture.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int i, int i2) {
                QrScanActivity.this.open();
            }

            @Override
            public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
                QrScanActivity.this.close();
                return true;
            }

            @Override
            public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int i, int i2) {
            }

            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
            }
        });
        if (checkSelfPermission("android.permission.CAMERA") != 0) {
            requestPermissions(new String[]{"android.permission.CAMERA"}, 1);
        }
    }

    @Override
    public void onPause() {
        this.running = false;
        close();
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == 1 && iArr.length > 0 && iArr[0] == 0) {
            if (this.texture.isAvailable()) {
                open();
            }
        } else if (i == 1) {
            Toast.makeText(this, "Camera unavailable. Import a QR image instead.", 1).show();
            finish();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        this.running = true;
        if (this.texture == null || !this.texture.isAvailable()) {
            return;
        }
        open();
    }
}
