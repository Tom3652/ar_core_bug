import 'package:ar_core_bug/camera_native.dart';
import 'package:ar_core_bug/camera_view_model.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

class CameraHomePage extends StatefulWidget {
  const CameraHomePage({super.key});

  @override
  State<CameraHomePage> createState() => _CameraHomePageState();
}

class _CameraHomePageState extends State<CameraHomePage> {
  @override
  Widget build(BuildContext context) {
    return OrientationBuilder(
      builder: (ctx, orientation) {
        onOrientationChanged(orientation);
        return Scaffold(
          backgroundColor: Colors.black,
          body: Stack(
            children: [
              const CameraNative(),
              Center(
                child: ElevatedButton(
                  onPressed: () {
                    pushPage();
                  },
                  child: Text("Push page"),
                ),
              ),
            ],
          ),
        );
      },
    );
  }

  /// Remove the statut bar when the orientation is landscape and
  /// reset when portrait
  void onOrientationChanged(Orientation orientation) {
    CameraViewModel.instance.currentOrientation = orientation;
  }

  void pushPage() {
    if (CameraViewModel.instance.currentOrientation == Orientation.portrait) {
      SystemChrome.setPreferredOrientations([DeviceOrientation.portraitUp]);
    } else {
      SystemChrome.setPreferredOrientations([DeviceOrientation.landscapeLeft]);
    }
    CameraViewModel.instance.pauseCamera();
    Navigator.push(
      context,
      MaterialPageRoute(
        builder: (ctx) => Scaffold(
          appBar: AppBar(leading: BackButton()),
          backgroundColor: Colors.blue,
        ),
      ),
    ).whenComplete(() {
      CameraViewModel.instance.resumeCamera();
      SystemChrome.setPreferredOrientations([
        DeviceOrientation.portraitUp,
        DeviceOrientation.landscapeRight,
        DeviceOrientation.landscapeLeft,
      ]);
    });
  }
}
