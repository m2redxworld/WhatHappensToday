# What Happens Today?

Sesle çalışan kişisel günlük planlayıcı. "Yarın akşam 7'de spor" dersin, uygulama günü, saati ve tekrarı cümleden çıkarıp plana ekler. Planın yanında alışveriş listesi, antrenman, yemek, adım, kilo, ilaç, evcil hayvan bakımı ve döngü takibi de aynı yerde durur.

Android için Kotlin ve Jetpack Compose ile yazıldı. Arayüz Türkçedir. Kayıtlar yalnızca telefonda tutulur; uygulamanın kendi sunucusu yoktur.

| | |
|---|---|
| Sürüm | 1.1 (`versionCode` 2) |
| Android | 8.0 ve üzeri (`minSdk` 26, `targetSdk` 37) |
| Paket | `com.m2redx.whtandroid` |
| Durum | Geliştiriliyor, henüz mağazada değil |

**İçindekiler:** [Özellikler](#özellikler) · [Kurulum](#kurulum) · [Teknik altyapı](#teknik-altyapı) · [Proje yapısı](#proje-yapısı) · [Nasıl çalışıyor](#nasıl-çalışıyor) · [Veritabanı](#veritabanı) · [Gizlilik ve izinler](#gizlilik-ve-izinler) · [Testler](#testler) · [Yapılanlar](#yapılanlar) · [Sıradakiler](#sıradakiler)

## Özellikler

**Plan**
- Sesle ya da yazarak ekleme. Gün, saat, bitiş saati ve tekrar Türkçe cümleden okunur. Saat söylenmezse uygulama bir saat önerir ve saat bölümü açık gelir; "tüm gün" denirse saat sorulmaz.
- Dört plan türü: etkinlik, görev, rutin, hatırlatma. Günlük, haftanın seçilen günlerinde, aylık ya da yıllık tekrar.
- Bugün ekranı: saate göre değişen bir gökyüzü ve her biri bir tepe olan planlar. Sıradaki plan en üstte yazar; bitenler tek satırda toplanır, kaçanlar yarına alınabilir, önceki günlerden kalanlar ayrı durur.
- Takvim ekranı: ay görünümü ve seçilen günün planı. Günler arasında kaydırarak geçilir.
- Arama: plan başlıkları ve notları, listelerdeki ürünler, antrenmanlardaki hareketler. Türkçe karakter yazmadan da bulur.
- Plana uzun basınca düzenleme, başka güne alma ve silme. Silme ve taşıma geri alınabilir.
- Bildirimle ya da alarm gibi çalarak hatırlatma.
- Sabah özeti (isteğe bağlı): seçilen saatte günün planlarını, yarım kalanları ve bitmek üzere olan ilaçları tek bildirimde toplar.
- Alışkanlık serisi: tekrar eden planların kaç gündür aksamadığı, en uzun seri ve ay ay geçmişi.
- Ana ekran widget'ı: ayın takvimi ve dokunulan günün planı, işaretleme, o güne sesle ya da yazarak ekleme.
- İstenirse telefon takvimindeki toplantılar da planda görünür (yalnızca okunur).

**Listeler ve sağlık**
- Alışveriş listesi: daha önce alınan ürünlerden öneri, ürün işaretleme.
- Ortak liste: aileyle tek bir alışveriş listesi. Hesap gerekmez, davet koduyla katılınır; internet yokken de açılır ve değiştirilir. Kendi Firebase projeni ister, ayarlanmazsa görünmez.
- Antrenman: hareket kataloğu ve çizimleri, her set için tekrar ve ağırlık ya da süre ve mesafe, son 30 günün grafiği.
- Hazır antrenmanlar, geçen seferki setleri tek dokunuşla doldurma ve set arası sayacı. Süre bitince ekran kapalıyken de titretir.
- Yemek: öğün öğün kayıt, kalori, karbonhidrat, protein ve yağ dağılımı. Günlük kalori ve protein hedefi; vücut bilgilerinden tahmin de önerilir.
- Sık yenenler listenin başında; bir öğün, geçen seferki haliyle tek dokunuşla eklenir.
- İlaç takibi: her saat için hatırlatma, kutuda kalan adet ve bitmeden uyarı. Dozu kullanıcı girer, uygulama doz önermez.
- Su: günlük bardak sayısı ve hedef, son 7 günün grafiği. Su hatırlatmasını tamamlamak da sayılır.
- Health Connect üzerinden günlük adım, kilo takibi ve bazal metabolizma (Mifflin-St Jeor).
- Haftalık özet, bir önceki haftayla karşılaştırmalı.
- Döngü takibi ve tahmini. Tahmin geçmiş kayıtların ortalamasıdır, tıbbi bir değerlendirme değildir.

**Kişisel**
- Profil, beden bilgileri, evcil hayvanlar ve bakım planları.
- Hareket ve kilo hedefi: buna göre hesaplanan günlük kalori ve protein tahmini, istenirse yemek hedefi olur.
- Beslenme biçimi, alerjiler ve yenmeyenler: yemek eklerken uymayabilecekler işaretlenir, uygun olanlar önerilir.
- Acil durum kartı: kan grubu, rahatsızlıklar, alerjiler, ilaçlar ve aranacak kişi tek ekranda.
- Alışkanlıklara, uyku, öğün ve iş saatlerine göre plan önerileri; yeni planın saati iş saatlerinin dışına önerilir. Yapay zekâ değil, sabit kurallarla üretilir.
- İlk açılışta Google hesabıyla ya da misafir olarak başlama. Uygulama iki durumda da aynı çalışır.
- Dosyaya yedek alma ve geri yükleme; istenince telefondaki bütün verileri silme.
- Açık, koyu ve sistemle uyumlu tema; büyük yazı ve ekran okuyucu düşünülerek yapıldı; geniş ekranda yan menü.

## Kurulum

Gerekenler: güncel Android Studio ve Android SDK 37.

```bash
git clone https://github.com/m2redxworld/WhatHappensToday.git
```

Projeyi Android Studio'da açıp `app` yapılandırmasını çalıştırmak yeterlidir. Komut satırından derlemek için:

```bash
./gradlew :app:assembleDebug
```

Debug sürümü ilk açılışta örnek planlar ve antrenmanlar ekler (`app/src/debug`). Release sürümünde örnek veri yoktur.

### Google ile bağlanma (isteğe bağlı)

Yalnızca profil adı ve fotoğrafı için kullanılır. Ayarlanmazsa uygulama olağan şekilde derlenir ve bu seçenek sunulmaz. Açmak için:

1. Google Cloud'da bir OAuth **Android** istemcisi oluştur: paket adı ve kullandığın imzanın SHA-1 değeri.
2. Aynı projede bir **Web** istemcisi oluştur.
3. Web istemcisinin kimliğini `local.properties` dosyasına yaz:

```properties
google.webClientId=...apps.googleusercontent.com
```

`local.properties` depoya girmez. Client secret gerekmez ve hiçbir yere yazılmamalıdır.

### Ortak liste (isteğe bağlı)

Bir Firebase projesi ister. Ayarlanmazsa uygulama olağan şekilde derlenir ve "Ortak liste" görünmez. Açmak için:

1. [Firebase konsolunda](https://console.firebase.google.com) bir proje oluştur ve `com.m2redx.whtandroid` paket adıyla bir Android uygulaması ekle.
2. **Authentication → Sign-in method** altında **Anonymous** yöntemini aç.
3. **Firestore Database** oluştur (üretim kipinde).
4. **Firestore → Rules** sekmesine [`firebase/firestore.rules`](firebase/firestore.rules) dosyasının tamamını yapıştırıp yayımla. Listeleri yalnızca üyelerinin görmesini bu kurallar sağlar; onlar olmadan kullanılmamalıdır.
5. İsteğe bağlı: `invites` koleksiyonunun `expiresAt` alanına bir TTL kuralı ekle; süresi dolan kodlar kendiliğinden silinir.
6. Proje ayarlarındaki üç değeri `local.properties` dosyasına yaz:

```properties
firebase.projectId=...
firebase.applicationId=1:...:android:...
firebase.apiKey=...
```

`google-services.json` derleme için gerekmez; `firebase.apiKey`, o dosyadaki `current_key` değeridir. Trafiği denetleyen ağlarda (örneğin bazı şirket ağları) uygulama, sertifikayı tanımadığı için sunucuya bağlanmaz. Bu değerler parola değildir ve uygulamanın içinde bulunur; veriyi koruyan kurallardır. Yine de depoya yazılmaz.

## Teknik altyapı

| Alan | Kullanılan |
|---|---|
| Dil ve derleme | Kotlin 2.4, Gradle 9.6, Android Gradle Plugin 9.4, KSP |
| Arayüz | Jetpack Compose, Material 3, Bricolage Grotesque yazı tipi |
| Mimari | MVVM, Repository, tek yönlü veri akışı (`StateFlow`) |
| Bağımlılık yönetimi | Hilt |
| Gezinme | Navigation Compose, `@Serializable` rotalar |
| Kayıtlar | Room, şema dosyaları ve otomatik geçişler |
| Ayarlar | DataStore Preferences |
| Eşzamanlılık | Coroutines ve Flow |
| Ses | Android `SpeechRecognizer` |
| Adım | Health Connect |
| Hesap | Credential Manager, Google ile oturum açma |
| Ortak liste | Firebase Authentication (anonim), Cloud Firestore |
| Yedek | kotlinx.serialization (JSON), gzip |
| Hatırlatma | `AlarmManager`, bildirimler |
| Widget | Jetpack Glance |

Sürümlerin tamamı [`gradle/libs.versions.toml`](gradle/libs.versions.toml) dosyasındadır.

## Proje yapısı

Tek modül (`app`), dört katman. Bağımlılıklar içe doğrudur: `presentation` ve `data`, `domain` katmanını kullanır; `domain` ne Android'i ne de bu ikisini tanır, yalnızca `core/time` içindeki Türkçe biçimlerden yararlanır. Tek istisna: `presentation/steps`, Health Connect izninin adını `data` katmanından alır.

```mermaid
flowchart LR
    UI["presentation<br/>ekranlar, ViewModel'ler"] --> D["domain<br/>modeller, kurallar, arayüzler"]
    DATA["data<br/>Room, DataStore, sistem servisleri"] --> D
    CORE["core<br/>tasarım, Hilt, zaman"] -.-> UI
```

```text
app/src/main/java/com/m2redx/whtandroid/
├── core/
│   ├── account/          Google oturumunun arayüzü
│   ├── designsystem/     Renkler, yazı tipi, ortak bileşenler
│   ├── di/               Hilt modülleri
│   ├── text/             Yarımlı adetlerin yazımı
│   └── time/             Saat akışı, Türkçe tarih biçimleri
├── domain/
│   ├── model/            Event, Workout, Food, Pet, Cycle...
│   ├── repository/       Depo arayüzleri
│   ├── speech/           Türkçe cümleden plan okuma
│   ├── recurrence/       Tekrarların hangi günlere düştüğü
│   ├── reminder/         Hatırlatma kuralları, sabah özeti
│   ├── plan/             Planlar ve toplantıları birleştirme, seriler
│   ├── search/           Planlarda arama ve sıralama
│   ├── suggestion/       Öneri kuralları
│   ├── health/           Antrenman gelişimi, haftalık özet
│   └── food/ shopping/ workout/   Kataloglar ve öneriler
├── data/
│   ├── local/            Room tabloları ve DAO'lar
│   ├── repository/       Depoların uygulamaları
│   ├── backup/           Yedek dosyasının biçimi
│   ├── shared/           Ortak listenin sunucusu
│   └── calendar/ profile/ reminder/ settings/ speech/ steps/ suggestion/
└── presentation/
    ├── navigation/       Rotalar, sekmeler, alt çubuk
    ├── today/ calendar/ health/ food/      Dört ana sekme
    ├── capture/ eventform/                 Ses ekranı ve plan formu
    ├── shopping/ workout/ steps/           Plan içerikleri ve adım kartı
    ├── sharedlist/                         Ortak liste
    ├── search/                             Arama ekranı
    ├── habit/                              Seri ve geçmiş
    ├── week/ suggestion/ cycle/ pet/ medicine/   Özet, öneriler, takipler
    ├── profile/ settings/ welcome/ intro/  Kişisel ekranlar ve ilk açılış
    ├── account/                            Google hesabına bağlanma
    ├── notice/                             "Geri al" bildirimi
    └── widget/                             Ana ekran widget'ı
```

Her ekran genellikle üç parçadan oluşur: `…Route` (ViewModel'i ve izinleri bağlar), durumsuz `…Screen` (yalnızca aldığı durumu çizer) ve `…ViewModel`.

## Nasıl çalışıyor

**Cümleden plana.** `SpeechRecognizer` metni üretir, [`SpokenPlan.kt`](app/src/main/java/com/m2redx/whtandroid/domain/speech/SpokenPlan.kt) sabit kurallarla gün, saat ve tekrarı ayıklar. Emin olunmayan sözcükler başlıkta kalır. Sonuç doğrudan kaydedilmez; dolu gelen form kullanıcıya gösterilir.

**Tekrarlar.** Tekrar eden plan tek satır olarak saklanır; kural, iCalendar'ın (RFC 5545) `DAILY`, `WEEKLY`, `MONTHLY` ve `YEARLY` kurallarının bir alt kümesidir. Ayın 29, 30 ya da 31'inde tekrar eden plan daha kısa aylarda ayın son gününe düşer; bu da kuralın içinde yazar (`BYMONTHDAY=28,29,30,31;BYSETPOS=-1`). Hangi günlere düştüğünü [`OccurrenceCalculator`](app/src/main/java/com/m2redx/whtandroid/domain/recurrence/OccurrenceCalculator.kt) okuma anında hesaplar. Tamamlanan günler ayrı tablodadır, böylece bir günü işaretlemek diğerlerini etkilemez.

**Arama.** [`PlanSearch`](app/src/main/java/com/m2redx/whtandroid/domain/search/PlanSearch.kt) sözcüklerin başlangıcına bakar ve karşılaştırmayı bellekte yapar, çünkü SQLite Türkçe harfleri tanımaz. Tekrar eden plan sonuçlarda bir kez, sıradaki günüyle çıkar; listesinde bir şey bulunan günler ayrıca görünür. Telefon takvimindeki toplantılar aranmaz.

**Hatırlatmalar.** [`ReminderCoordinator`](app/src/main/java/com/m2redx/whtandroid/domain/reminder/ReminderCoordinator.kt) her zaman yalnızca bir sonraki anı kurar. Alarm geldiğinde gerisi planlardan yeniden hesaplanır; bu yüzden silinen ya da değişen bir plandan artık alarm kalmaz. Telefon yeniden başlatıldığında da tekrar kurulur. Sabah özeti de aynı yoldan kurulur, günde bir kez gelir; telefon kapalıysa en çok 4 saat gecikmeyle gösterilir, daha geç kalırsa o gün atlanır.

**İlaçlar.** İlacın her saati, ilaca bağlı ve her gün tekrar eden bir plandır; hatırlatma, işaretleme ve seri bu yüzden ayrıca yazılmadı. Doz nereden işaretlenirse işaretlensin kutudaki adet aynı işlemde düşer, geri alınınca eklenir. Adetler yarımlık olarak saklanır, böylece yarım tablet de sayılabilir.

**Seriler.** [`Streaks.kt`](app/src/main/java/com/m2redx/whtandroid/domain/plan/Streaks.kt) yalnızca planın düştüğü günlere bakar; haftada üç gün yapılan bir spor aradaki günlerde seriyi bozmaz. Bugün henüz yapılmadıysa seri bozulmuş sayılmaz.

**Kâğıt manzara.** Yeni tasarımın renkleri ve çizimleri [`core/designsystem/paper`](app/src/main/java/com/m2redx/whtandroid/core/designsystem/paper) paketinde. Gökyüzü 06:00, 17:00 ve 20:00’de değişir, koyu temada hep gecedir. Planın yanındaki çizimi [`PlanPicture.kt`](app/src/main/java/com/m2redx/whtandroid/domain/plan/PlanPicture.kt) planın türüne ve başlığındaki sözcüklere bakarak seçer. Şimdilik yalnızca Bugün ekranı ve alt menü bu tasarımda, diğer ekranlar sırayla geçecek.

**Widget.** [`DayAgenda`](app/src/main/java/com/m2redx/whtandroid/domain/plan/DayAgenda.kt) ayın her günü için planın kalanını ve bunun zamanla ne zaman değişeceğini hesaplar. Her gün tekrarlanan planlar takvimde nokta koymaz, yoksa her günde nokta olurdu. Takvimde seçilen gün widget'ın kendi durumunda tutulur ve ertesi gün unutulur. Yer varsa takvim planın üstünde, alçak widget'ta yanında durur; çok küçükse yalnızca bugün görünür. Widget, plan değişince uygulama tarafından, vakit geçince de bir sistem zamanlayıcısıyla yenilenir (en çok 10 dakika gecikebilir). Ana ekranı başkaları da görebileceği için döngü hatırlatması widget'ta gösterilmez. Dokunmalar, diğer uygulamalara kapalı bir giriş (`WidgetEntry`) üzerinden açılır.

**Su.** Her gün için içilen bardak sayısı tutulur. Başlığı su içmekle ilgili bir plan ("Su iç (2 bardak)" gibi) nereden tamamlanırsa tamamlansın aynı işlemde o günün suyuna eklenir, geri alınınca düşülür. Hedef, hatırlatma önerilerinin kullandığı ayarla aynıdır.

**Ortak liste.** Herkes adsız bir hesapla girer; bir listeyi görmek için üyesi olmak, üye olmak için de geçerli bir davet kodu gerekir. Bunu uygulama değil sunucudaki [`firestore.rules`](firebase/firestore.rules) denetler. Kod 8 karakterdir ve 24 saat geçer. Listeyi açan kişi başkalarını çıkarabilir; çıkarılanın katıldığı kod da silinir. O ayrılırsa liste kalanlardan birine geçer, son kişi ayrılırsa silinir. Ürünler önce telefondaki kopyaya yazılır, bağlantı gelince gönderilir; davet, katılma ve ayrılma ise internet ister. İlk liste açılana ya da bir koda katılana kadar sunucuya hiçbir şey gitmez.

**Verileri silme.** [`LocalDataEraser`](app/src/main/java/com/m2redx/whtandroid/data/repository/LocalDataEraser.kt) önce ortak listeden çıkar, sonra sırayla bütün tabloları, açık bildirimleri, fotoğrafları ve en son ayarları siler. Ortak listeden çıkmak internet ister; bağlantı yoksa hiçbir şey silinmeden kullanıcıya söylenir. Ayarlar silinince uygulama karşılama ekranına döner. Yarıda bir hata olursa kullanıcıya söylenir ve işlem yeniden denenebilir. Kullanıcı verisi yeni bir yere yazılırsa burası da güncellenmelidir.

**Günlük ihtiyaç.** [`NutritionGoal.kt`](app/src/main/java/com/m2redx/whtandroid/domain/model/NutritionGoal.kt) bazal metabolizmayı hareketle çarpar. Kilo vermek için en çok beşte bir ve en çok 500 kcal düşer, hiçbir zaman bazal metabolizmanın ya da 1.200 kcal'nin altına inmez; almak için 300 kcal ekler. Hedef kilo boya göre sağlıklı aralığın altındaysa (beden kitle indeksi 18,5) ve 18 yaşından küçükler için sayı verilmez. Tahmin, kullanıcı seçmeden yemek hedefinin yerine geçmez.

**Yemek uyarıları.** [`Ingredients.kt`](app/src/main/java/com/m2redx/whtandroid/domain/food/Ingredients.kt) yiyeceğin adındaki kelimelerden içinde genellikle ne olduğunu bulur. Tarifi bilmediği için her şeyi yakalayamaz, ekranda da böyle yazar. Kataloğa yeni bir yiyecek eklenince kelime listesi de gözden geçirilmelidir.

**Yedekleme.** Bütün tablolar ve ayarlar tek dosyaya yazılır: sıkıştırılmış JSON, biçim numarasıyla. Geri yüklemede dosya önce tamamen okunup doğrulanır, sonra tek işlemde eskisinin yerine geçer; bir adım başarısız olursa hiçbir şey değişmez. Daha yeni biçimdeki dosyalar reddedilir. Yeni bir tablo eklendiğinde `BackupTables` ve `BackupDao` da güncellenmelidir; bunu unutmayı bir test yakalar. Tabloya eklenen her yeni alanın varsayılan değeri olmalıdır, yoksa eski yedekler okunamaz.

## Veritabanı

Room, sürüm 10. Şemalar [`app/schemas`](app/schemas) altında tutulur ve geçişler bunlara karşı test edilir.

| Sürüm | Eklenen |
|---|---|
| 1 | `events`, `event_completions` |
| 2 | `shopping_items`, `shopping_products`, plan kategorisi |
| 3 | `workout_exercises`, `workout_sets` |
| 4 | `food_entries` |
| 5 | Yemeklere karbonhidrat, protein, yağ |
| 6 | `pets`, planın evcil hayvanı |
| 7 | `weights` |
| 8 | `periods`, plana özel alarm seçimi |
| 9 | `water_days` |
| 10 | `medicines`, planın ilacı, `workout_templates`, `workout_template_exercises` |

## Gizlilik ve izinler

- Ortak liste dışındaki kayıtlar telefonda kalır ve Android'in bulut yedeğine girmez. Yeni telefona doğrudan aktarım açıktır.
- Profildeki sağlık bilgileri, alerjiler ve acil durumda aranacak kişi yalnızca telefonda durur. Arama düğmesi numarayı telefon uygulamasına yazar; aramayı kullanıcı başlatır, izin istenmez.
- Ortak listeyi kullanırsan listedeki ürünler, orada yazdığın ad ve adsız bir kullanıcı numarası Firebase'de durur. Bunları listenin üyeleri ve Firebase projesinin sahibi görebilir. Kendi market planların gönderilmez.
- Ses kaydı saklanmaz. Konuşmayı telefondaki ses tanıma hizmeti çevirir; bu hizmet sesi kendi sunucularına gönderebilir.
- Yedek dosyası sağlık bilgilerini ve kendi seçtiğin profil fotoğrafını da içerir, şifresizdir. Google hesabı, takvim seçimi, adımlar ve ortak liste dosyaya girmez.
- "Tüm verilerimi sil" bu telefondaki verileri siler ve ortak listeden çıkarır; eklediğin ürünler listede başkaları varsa onlarda kalır. Dışarıya kaydedilen yedek dosyaları da kalır.
- Depoda anahtar ya da gizli bilgi bulunmaz.

| İzin | Neden |
|---|---|
| `RECORD_AUDIO` | Sesle ekleme. İsteğe bağlı, her şey yazarak da yapılabilir. |
| `POST_NOTIFICATIONS` | Hatırlatmalar |
| `USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` | Hatırlatmanın zamanında gelmesi |
| `RECEIVE_BOOT_COMPLETED` | Yeniden başlatınca hatırlatmaları kurma |
| `READ_CALENDAR` | Toplantıları gösterme. İsteğe bağlı. |
| `health.READ_STEPS` | Adımları gösterme. İsteğe bağlı. |
| `VIBRATE` | Set arası bitince titreme |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Bağlı Google hesabının fotoğrafı ve ortak liste |

Kullanılan kütüphaneler birkaç izin daha ekler: `WAKE_LOCK` ve `FOREGROUND_SERVICE` (widget'ın yenilenmesi), `USE_BIOMETRIC` ve `USE_FINGERPRINT` (Google ile oturum açma), `READ_GSERVICES` (Firebase).

## Testler

364 test var: 244 birim, 120 cihaz testi (2 Ocak 2027). Ortak listenin sunucusuyla konuşan 4 cihaz testi öykünücü ister, yoksa atlanır. Sunucu kuralları için ayrıca 8 test var.

Birim testleri ve lint:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

Cihaz testleri (Room, geçişler, yedekleme, ekranlar ve uçtan uca gezinme):

```bash
./gradlew :app:connectedDebugAndroidTest
```

Ortak liste, gerçek bir proje olmadan Firebase öykünücüsüyle denenir (Node.js ve Java ister):

```bash
cd firebase && npm install && npm test   # sunucu kuralları
npm run emulators                        # öykünücüyü açık tutar
```

```bash
./gradlew :app:connectedDebugAndroidTest -PfirebaseEmulator=10.0.2.2
```

Cihaz testleri bağlı telefondaki uygulamayı ve kayıtlarını silebilir. Ayrı bir emülatörde, uygulama kurulu değilken çalıştırılmalıdır.

## Yapılanlar

**22 Aralık 2026**
- Compose, Hilt ve tema temeli; yerel plan kayıtları; Bugün ekranı ve gezinme.
- Açık ve koyu temalı tasarım.

**23 Aralık 2026**
- Sesle ekleme, plan formu ve takvim.
- Ayarlar; hatırlatma bildirimleri; yatay ekran ve tablet düzeltmeleri.

**24 Aralık 2026**
- Telefon takvimindeki toplantılar, Google ile profil, günler arasında kaydırma.
- Alışveriş listeleri, antrenman kaydı, yemek sekmesi, gelişim grafiği, adımlar.
- Profil, evcil hayvanlar, beden bilgileri, kilo, haftalık özet, yeni simge.
- Çalan hatırlatmalar, öneriler, döngü takibi, animasyonlu tanıtım.

**25 Aralık 2026**
- Cümleden gün, saat ve tekrar okuma.
- Kullanım iyileştirmeleri: sade form, kaydetmeden çıkarken uyarı, geri alma, yarım kalan planlar, uzun basma menüsü, yazarak ekleme, seçili sekmenin adı, sadeleşen Spor ekranı.
- Yedek alma ve geri yükleme.
- Antrenman ve alışveriş listesinde "Kaydet", antrenmanlarda "+" düğmesi; bazal metabolizma kartında eksik bilginin adı.
- Sağ altta sarı "Yaz" baloncuğu.

**26 Aralık 2026**
- Ana ekran widget'ı.

**27 Aralık 2026**
- Su takibi: günlük kart, hedef, 7 günlük grafik, hatırlatmadan "İçtim".
- Aylık ve yıllık tekrar, cümleden de okunur.
- Takvim ekranından planlarda, listelerde ve antrenmanlarda arama.

**28 Aralık 2026**
- Ayarlar'da "Tüm verilerimi sil".
- İlk açılışta "Google hesabınla bağlan" ve "Misafir olarak devam et".

**29 Aralık 2026**
- Takvim ayarında, yeni eklenen hesabın toplantılarının birkaç dakika sürebileceği bilgisi.
- Doğum tarihi takvimden seçilir; girilmeyen vücut bilgileri Profil'de "Ekle" ile durur.
- Yayın sürümünde kod ve kaynak küçültme. Ana ekran aracının ihtiyaç duyduğu iki kural `app/proguard-rules.pro` dosyasında; onlar olmadan araç yayın sürümünde yüklenmiyor.
- Uygulama TalkBack ile gezildi: sekme sırası, planın saatiyle birlikte okunması, arama alanlarının adı, listeye eklemenin sesli onayı ve tek seçimli etiketler düzeltildi.

**30 Aralık 2026**
- Sabah özeti bildirimi.
- Alışkanlık serisi ve geçmişi.
- Hazır antrenmanlar, "Geçen seferkini doldur" ve set arası sayacı.
- Günlük kalori ve protein hedefi; sık yenenler ve "Geçen seferkinin aynısı".
- İlaç takibi ve kutu bitmeden uyarı.
- Yeni planda "Tüm gün" kapalı gelir, saat önerilir.
- Widget'ta ayın takvimi ve seçilen günün planı.

**31 Aralık 2026**
- 30 Aralık'ta eklenenler küçültülmüş sürümde ve TalkBack ile denendi. İlaç saati ve yeni kutu düğmelerinin okunuşu, set arası sayacında odağın kaybolması ve widget'ta seçili günün okunmaması düzeltildi.
- Widget takviminde her gün tekrarlanan planlar artık nokta koymuyor.
- Ortak alışveriş listesi: davet koduyla katılma, internetsiz kullanım, kişi çıkarma ve ayrılma.

**1 Ocak 2027**
- Profilde dört yeni bölüm: hareket ve hedef, beslenme, günlük düzen, sağlık ve acil durum.
- Kalori ve protein tahmini kilo hedefine göre; kilo kartında hedefe kalan.
- Yemek eklerken uyarılar ve uygun yiyecek önerileri, hedefi olanlara spor önerisi, iş saatleri dışına saat önerisi.

## Sıradakiler

- Ortak listenin iki gerçek telefonla denenmesi. Sunucu kuralları gerçek Firebase projesinde denendi; uygulama ise yalnızca öykünücüyle.
- Yayın hazırlığı.

Yapay zekâ önerileri yayın hazırlığına bırakıldı. Eklendiğinde isteğe bağlı olacak ve telefondan yalnızca plan başlıkları, tarihleri ve saatleri çıkacak.

**Bilinen eksikler:** Gerçek telefonda ses tanıma denendi; son eklenenler yalnızca emülatörde denendi. Yatay düzen ekran okuyucuyla denenmedi. Küçültülmüş yayın sürümü emülatörde elle denendi; otomatik testler küçültülmemiş sürümde çalışır.

## Lisans

Bricolage Grotesque yazı tipi SIL Open Font License ile dağıtılır: [`BricolageGrotesque-OFL.txt`](app/src/main/assets/licenses/BricolageGrotesque-OFL.txt). Projenin kendisi için henüz bir lisans seçilmedi.
