-renamesourcefileattribute x
-keepattributes SourceFile,LineNumberTable
# جسر الواجهة: تناديه الصفحة بالاسم (NativeApp.xxx)
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
