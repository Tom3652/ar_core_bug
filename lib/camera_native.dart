import 'package:ar_core_bug/camera_view_model.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';

class CameraNative extends StatefulWidget {
  const CameraNative({super.key});

  @override
  _CameraNativeState createState() => _CameraNativeState();
}

class _CameraNativeState extends State<CameraNative> {
  @override
  void initState() {
    CameraViewModel.instance.initCamera();
    super.initState();
  }

  @override
  void dispose() {
    CameraViewModel.instance.disposeCamera();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    // This is used in the platform side to register the view.
    const String viewType = 'AndroidCameraView';
    // Pass parameters to the platform side.
    final Map<String, dynamic> creationParams = <String, dynamic>{};

    return ChangeNotifierProvider.value(
      value: CameraViewModel.instance,
      child: Consumer<CameraViewModel>(
        builder: (context, model, child) {
          return !model.cameraGranted
              ? Center(child: Text("Camera permission missing"))
              : PlatformViewLink(
                  viewType: viewType,
                  surfaceFactory:
                      (
                        BuildContext context,
                        PlatformViewController controller,
                      ) {
                        return PlatformViewSurface(
                          controller: controller,
                          hitTestBehavior:
                              PlatformViewHitTestBehavior.transparent,
                          gestureRecognizers:
                              const <Factory<OneSequenceGestureRecognizer>>{},
                        );
                      },
                  onCreatePlatformView: (PlatformViewCreationParams params) {
                    return PlatformViewsService.initSurfaceAndroidView(
                        id: params.id,
                        viewType: viewType,
                        layoutDirection: TextDirection.ltr,
                        creationParams: creationParams,
                        creationParamsCodec: const StandardMessageCodec(),
                      )
                      ..addOnPlatformViewCreatedListener(
                        params.onPlatformViewCreated,
                      )
                      ..create();
                  },
                );
        },
      ),
    );
  }
}
