# Wear Files (`documentUIwearOS`)

Wear OS cihazlarda eksik olan **DocumentsUI / Storage Access Framework (SAF)** dosya seçici ve dosya gezgini deneyimini sağlamak için **Android Kotlin + Jetpack Compose for Wear OS** ile geliştirilmiş bağımsız (standalone) dosya yöneticisi.

## Özellikler

### Tam DocumentsUI / SAF Desteği
Diğer Wear OS ve sideload edilmiş Android uygulamalarının başlattığı sistem dosya seçici intent'lerine doğrudan yanıt verir ve gerçek bir `DocumentsProvider` (`WearDocumentsProvider`) üzerinden kalıcı izinli (`FLAG_GRANT_PERSISTABLE_URI_PERMISSION`) SAF URI'ları döndürür:

- `android.intent.action.OPEN_DOCUMENT` (tekli & `EXTRA_ALLOW_MULTIPLE` çoklu seçim, MIME filtresi)
- `android.intent.action.GET_CONTENT` (tekli & çoklu içerik seçimi)
- `android.intent.action.CREATE_DOCUMENT` (`EXTRA_TITLE` & MIME uzantı desteği ile yeni dosya oluşturma)
- `android.intent.action.OPEN_DOCUMENT_TREE` (`DocumentFile.fromTreeUri()` ve `isChildDocument` destekli klasör ağacı seçimi)

### Wear OS İçin Tasarlanmış Dosya Gezgini
- **Döner çerçeve / kurma kolu (Rotary) desteği** ve yuvarlak OLED ekranlara uygun `ScalingLazyColumn` arayüzü
- **Depolama kökleri ve hızlı klasörler**: Dahili Depolama (`/storage/emulated/0`), Uygulama Depolaması, İndirilenler, Belgeler, Resimler, Müzik, DCIM + doluluk göstergesi
- **Dosya işlemleri**: Klasör oluşturma, yeniden adlandırma, kopyalama, taşıma, toplu seçim, silme, sıralama (Ad/Tarih/Boyut), gizli dosyaları gösterme ve arama
- **Dahili önizleyiciler**: Saat ekranında metin/kod/log görüntüleyici (64 KB güvenli önizleme) ve bellek dostu görsel görüntüleyici
- **Wear OS Klavye (`RemoteInput`)** + satır içi metin girişi desteği
- **Türkçe ve İngilizce** arayüz

## Depolama İzni (Wear OS 3+ / Android 11+)

Bazı Wear OS sürümlerinde sistem ayarları **Tüm Dosyalara Erişim (`MANAGE_EXTERNAL_STORAGE`)** ekranını gizleyebilir. Uygulama içindeki *Depolama İzni* ekranından ayarları açabilir veya gerekirse ADB ile tek komutta etkinleştirebilirsiniz:

```bash
# Release build
adb shell appops set com.bruhmomentumtr.wearfiles MANAGE_EXTERNAL_STORAGE allow

# Debug build
adb shell appops set com.bruhmomentumtr.wearfiles.debug MANAGE_EXTERNAL_STORAGE allow
```

## Derleme ve Test

```bash
# Birim testleri
./gradlew testDebugUnitTest

# Debug ve Release APK derleme
./gradlew assembleDebug assembleRelease
```

## GitHub Actions CI/CD

`.github/workflows/android-build.yml` iş akışı her `push`, `pull_request`, manuel `workflow_dispatch` veya `v*` etiketi için:
1. Birim testlerini (`testDebugUnitTest`) çalıştırır
2. Android Lint (`lintDebug`) kontrolü yapar
3. Debug ve Release APK dosyalarını derleyip artifact olarak yükler
4. Opsiyonel olarak `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` gizli anahtarları tanımlıysa imzalı Release APK üretir
5. `v*` etiketlerinde otomatik GitHub Release oluşturur