# Sayfadan çağrılan köprü yöntemleri adlarıyla kalmalı
-keepclassmembers class com.benim.kanalkocu.Kopru {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
-keepattributes *Annotation*
-keep class com.benim.kanalkocu.Bekci { *; }
