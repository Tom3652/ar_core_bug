
package com.test.ar_core_bug;

import android.app.Activity;
import android.content.res.AssetManager;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.media.Image;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;

import androidx.lifecycle.MutableLiveData;

import com.google.ar.core.ArCoreApk;
import com.google.ar.core.Camera;
import com.google.ar.core.CameraConfig;
import com.google.ar.core.CameraConfigFilter;
import com.google.ar.core.Config;
import com.google.ar.core.Earth;
import com.google.ar.core.Frame;
import com.google.ar.core.GeospatialPose;
import com.google.ar.core.Plane;
import com.google.ar.core.Pose;
import com.google.ar.core.Session;
import com.google.ar.core.TrackingState;
import com.google.ar.core.exceptions.CameraNotAvailableException;
import com.google.ar.core.exceptions.FineLocationPermissionNotGrantedException;
import com.google.ar.core.exceptions.GooglePlayServicesLocationLibraryNotLinkedException;
import com.google.ar.core.exceptions.MissingGlContextException;
import com.google.ar.core.exceptions.NotYetAvailableException;
import com.google.ar.core.exceptions.ResourceExhaustedException;
import com.google.ar.core.exceptions.SessionPausedException;
import com.google.ar.core.exceptions.UnavailableApkTooOldException;
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException;
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException;
import com.google.ar.core.exceptions.UnavailableSdkTooOldException;
import com.google.ar.core.exceptions.UnsupportedConfigurationException;

import com.test.ar_core_bug.samplerender.Framebuffer;
import com.test.ar_core_bug.samplerender.SampleRender;
import com.test.ar_core_bug.samplerender.arcore.BackgroundRenderer;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Main activity for the Geospatial API example.
 *
 * <p>This example shows how to use the Geospatial APIs. Once the device is localized, anchors can
 * be created at the device's geospatial location. Anchor locations are persisted across sessions
 * and will be recreated once localized.
 */
public class ArController implements SampleRender.Renderer {

    public ArController(Activity activity, GLSurfaceView surfaceView, AssetManager assetManager) {
        this.surfaceView = surfaceView;
        this.activity = activity;
        sampleRender = new SampleRender(surfaceView, this, assetManager);
        displayRotationHelper = new DisplayRotationHelper(activity);
    }

    private final Activity activity;
    private static final String TAG = ArController.class.getSimpleName();

    private static final float Z_NEAR = 0.1f;
    private static final float Z_FAR = 1000f;

    // Rendering. The Renderers are created here, and initialized when the GL surface is created.
    private final GLSurfaceView surfaceView;

    private Session session;
    private final DisplayRotationHelper displayRotationHelper;
    private final SampleRender sampleRender;

    private BackgroundRenderer backgroundRenderer;
    private Framebuffer virtualSceneFramebuffer;
    private boolean hasSetTextureNames = false;

    private final float[] viewMatrix = new float[16];
    private final float[] projectionMatrix = new float[16];

    private boolean isSessionResumed = false;
    private boolean installRequested = false;

    public void dispose() {
        if (session != null) {
            session.close();
            session = null;
        }
    }

    public void resume() {
        isSessionResumed = true;
        createSession();
        surfaceView.onResume();
        displayRotationHelper.onResume();
    }

    public void createSession() {
        Exception exception = null;
        String message = null;
        if (session == null) {

            try {

                switch (ArCoreApk.getInstance().requestInstall(activity, !installRequested)) {
                    case INSTALL_REQUESTED:
                        installRequested = true;
                        return;
                    case INSTALLED:
                        break;
                }

                // Create the session.
                // Plane finding mode is default on, which will help the dynamic alignment of terrain
                // anchors on ground.
                session = new Session(activity.getApplicationContext());
            } catch (
                    UnavailableArcoreNotInstalledException e) { //| UnavailableUserDeclinedInstallationException e) {
                message = "Please install ARCore";
                exception = e;
            } catch (UnavailableApkTooOldException e) {
                message = "Please update ARCore";
                exception = e;
            } catch (UnavailableSdkTooOldException e) {
                message = "Please update this app";
                exception = e;
            } catch (UnavailableDeviceNotCompatibleException e) {
                message = "This device does not support AR";
                exception = e;
            } catch (Exception e) {
                message = "Failed to create AR session";
                exception = e;
            }

            if (message != null) {
                Log.e(TAG, "Exception creating session", exception);
                return;
            }
        }

        // Note that order matters - see the note in onPause(), the reverse applies here.
        try {
            session.pause();
            configureSession();
            // To record a live camera session for later playback, call
            // `session.startRecording(recordingConfig)` at anytime. To playback a previously recorded AR
            // session instead of using the live camera feed, call
            // `session.setPlaybackDatasetUri(Uri)` before calling `session.resume()`. To
            // learn more about recording and playback, see:
            // https://developers.google.com/ar/develop/java/recording-and-playback
            session.resume();
        } catch (CameraNotAvailableException e) {
            message = "Camera not available. Try restarting the app.";
            exception = e;
        } catch (GooglePlayServicesLocationLibraryNotLinkedException e) {
            message = "Google Play Services location library not linked or obfuscated with Proguard.";
            exception = e;
        } catch (FineLocationPermissionNotGrantedException e) {
            message = "The Android permission ACCESS_FINE_LOCATION was not granted.";
            exception = e;
        } catch (UnsupportedConfigurationException e) {
            message = "This device does not support GeospatialMode.ENABLED.";
            exception = e;
        } catch (SecurityException e) {
            message = "Camera failure or the internet permission has not been granted.";
            exception = e;
        }

        if (message != null) {
            session = null;
            Log.e(TAG, "Exception configuring and resuming the session", exception);
        }
    }

    public void pause() {
        isSessionResumed = false;
        if (session != null) {
            // Note that the order matters - GLSurfaceView is paused first so that it does not try
            // to query the session. If Session is paused before GLSurfaceView, GLSurfaceView may
            // still call session.update() and get a SessionPausedException.
            displayRotationHelper.onPause();
            surfaceView.onPause();
            session.pause();
        }
    }

    @Override
    public void onSurfaceCreated(SampleRender render) {
        // Prepare the rendering objects. This involves reading shaders and 3D model files, so may throw
        // an IOException.
        try {
            backgroundRenderer = new BackgroundRenderer(render);
            virtualSceneFramebuffer = new Framebuffer(render, /* width= */ 1, /* height= */ 1);

            backgroundRenderer.setUseDepthVisualization(render, false);
            backgroundRenderer.setUseOcclusion(render, false);

        } catch (IOException e) {
            Log.e(TAG, "Failed to read a required asset file", e);
        }
    }

    @Override
    public void onSurfaceChanged(SampleRender render, int width, int height) {
        displayRotationHelper.onSurfaceChanged(width, height);
        virtualSceneFramebuffer.resize(width, height);
        // mWidth = width;
        // mHeight = height;
    }

    @Override
    public void onDrawFrame(SampleRender render) {
        if (session == null) {
            return;
        }

        // Texture names should only be set once on a GL thread unless they change. This is done during
        // onDrawFrame rather than onSurfaceCreated since the session is not guaranteed to have been
        // initialized during the execution of onSurfaceCreated.
        if (!hasSetTextureNames) {
            session.setCameraTextureNames(
                    new int[]{backgroundRenderer.getCameraColorTexture().getTextureId()});
            hasSetTextureNames = true;
        }

        // -- Update per-frame state

        // Notify ARCore session that the view size changed so that the perspective matrix and
        // the video background can be properly adjusted.
        displayRotationHelper.updateSessionIfNeeded(session);
        // updateStreetscapeGeometries(session.getAllTrackables(StreetscapeGeometry.class));

        // Obtain the current frame from ARSession. When the configuration is set to
        // UpdateMode.BLOCKING (it is by default), this will throttle the rendering to the
        // camera framerate.
        Frame frame = null;
        try {
            if (isSessionResumed) {
                frame = session.update();
            }
        } catch (CameraNotAvailableException | MissingGlContextException |
                 SessionPausedException e) {
            Log.e(TAG, "onDrawFrame Exception : ", e);
            return;
        }
        if (frame != null) {
            Camera camera = frame.getCamera();

            // BackgroundRenderer.updateDisplayGeometry must be called every frame to update the coordinates
            // used to draw the background camera image.
            backgroundRenderer.updateDisplayGeometry(frame);

            // -- Draw background
            if (frame.getTimestamp() != 0) {
                // Suppress rendering if the camera did not produce the first frame yet. This is to avoid
                // drawing possible leftover data from previous sessions if the texture is reused.
                backgroundRenderer.drawBackground(render);
            }

            // If not tracking, don't draw 3D objects.
            if (camera.getTrackingState() != TrackingState.TRACKING) {
                return;
            }

            // -- Draw virtual objects

            // Get projection matrix.
            camera.getProjectionMatrix(projectionMatrix, 0, Z_NEAR, Z_FAR);

            // Get camera matrix and draw.
            camera.getViewMatrix(viewMatrix, 0);


            render.clear(virtualSceneFramebuffer, 0f, 0f, 0f, 0f);

            // Compose the virtual scene with the background.
            backgroundRenderer.drawVirtualScene(render, virtualSceneFramebuffer, Z_NEAR, Z_FAR);
        }
    }


    /**
     * Configures the session with feature settings.
     */
    private void configureSession() {
        // Earth mode may not be supported on this device due to insufficient sensor quality.
        if (!session.isGeospatialModeSupported(Config.GeospatialMode.ENABLED)) {
            return;
        }

        Config config = session.getConfig();
        config = config.setGeospatialMode(Config.GeospatialMode.ENABLED)
                .setPlaneFindingMode(Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL)
                .setFocusMode(Config.FocusMode.AUTO);

        Size selectedSize = new Size(0, 0);

        CameraConfig selectedCameraConfig = null;

        CameraConfigFilter filter = new CameraConfigFilter(session);
        filter.setTargetFps(EnumSet.of(CameraConfig.TargetFps.TARGET_FPS_60));
        List<CameraConfig> cameraConfigsList = session.getSupportedCameraConfigs(filter);
        if (cameraConfigsList.isEmpty()) {
            filter = new CameraConfigFilter(session);
            cameraConfigsList = session.getSupportedCameraConfigs(filter);
        }
        for (CameraConfig currentCameraConfig : cameraConfigsList) {
            Size cpuImageSize = currentCameraConfig.getImageSize();
            Size gpuTextureSize = currentCameraConfig.getTextureSize();
            Log.d(TAG, "CurrentCameraConfig CPU image size:" + cpuImageSize + " GPU texture size:" + gpuTextureSize);

            // Adapt this check to your needs
            if (gpuTextureSize.getWidth() >= selectedSize.getWidth() && cpuImageSize.getWidth() >= selectedSize.getWidth()) {
                selectedSize = gpuTextureSize;
                selectedCameraConfig = currentCameraConfig;
            }
        }

        if (selectedCameraConfig != null) {
            Log.d(TAG, "Selected CameraConfig CPU image size:" + selectedCameraConfig.getImageSize() + " GPU texture size:" + selectedCameraConfig.getTextureSize());
            session.setCameraConfig(selectedCameraConfig);
        }

        session.configure(config);
    }

}

