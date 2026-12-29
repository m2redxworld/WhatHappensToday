# Only for what the libraries' own rules miss. Everything else is kept by them or by the manifest.

# The widget creates its actions by class name. Glance keeps the class but not the constructor that this needs.
-keepclassmembers class * extends androidx.glance.appwidget.action.ActionCallback {
    <init>();
}

# The widget is drawn by WorkManager, which creates this one by class name as well and has the same gap.
-keepclassmembers class * extends androidx.work.InputMerger {
    <init>();
}
