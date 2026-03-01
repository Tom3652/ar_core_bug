import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:permission_handler/permission_handler.dart';

class CameraViewModel extends ChangeNotifier {
  static final CameraViewModel instance = CameraViewModel();

  final MethodChannel _channel = const MethodChannel("CameraService");

  Orientation currentOrientation = Orientation.portrait;

  bool stop = false;

  bool paused = false;

  bool cameraGranted = false;

  Future<void> initCamera() async {
    bool location = (await Permission.location.request()).isGranted;
    cameraGranted = (await Permission.camera.request()).isGranted;
    if (cameraGranted && location) {
      await initialize();
      notifyListeners();
    }
  }

  /// Resume the camera preview if this one was previously paused.
  /// Otherwise, initialize a new [CameraController].
  Future<void> initialize() async {
    try {
      await _channel.invokeMethod("initialize");
    } catch (e) {
      debugPrint("$e");
    }
  }

  /// Help to handle the camera's lifecycle.
  ///
  /// In the newest versions of Android, developers are responsible for managing the state.
  /// Release the camera and its resources attached.
  /// [CameraController] initialize() method must be called again after dispose().
  void disposeCamera() {
    debugPrint("Camera dispose asked");
    try {
      _channel.invokeMethod("dispose");
    } catch (e) {
      debugPrint("$e");
    }
  }

  void pauseCamera() {
    try {
      _channel.invokeMethod("pause");
    } catch (e) {
      debugPrint("$e");
    }
  }

  Future<void> resumeCamera() async {
    try {
      _channel.invokeMethod("resume");
    } catch (e) {
      debugPrint("$e");
    }
  }
}
