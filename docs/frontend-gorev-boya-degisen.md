# satmis.com Frontend Görevi 13: Boya / Değişen Parça Şeması

Proje kökündeki `CLAUDE.md` dosyasını oku ve oradaki kurallara uy. İlan formunu (`ListingForm`, `CreateListingPage`, `EditListingPage`), Zod şemasını, ilan detay sayfasını ve satılmış araç detay sayfasını oku; aynı kalıpları kullan.

Bu belgedeki adımları **sırayla** uygula. Her adımdan sonra `npm run lint` ve `npm run build` çalıştır, hata varsa düzelt, sonra devam et. Bana soru sormadan ilerle. Karar vermen gerekirse bu belgeye en yakın seçeneği seç ve sonda raporla.

**Ön koşul:** Görev 12 (yorumlar) tamamlanmış olmalı. Tamamlanmamışsa **dur ve bana bildir**.

## Hedef

Satıcı, ilan verirken aracın 13 kaporta parçasının her biri için durum seçer: orijinal, lokal boyalı, boyalı ya da değişmiş. İlan detayında bu bilgi, aracın **kuş bakışı (üstten) çizimi** üzerinde parçalar renklendirilerek gösterilir. Altında renk açıklaması (lejant) ve parça listesi olur.

Sözleşme: backend reposundaki `docs/frontend-api.md` → "Oluşturma ve güncelleme gövdesi" (`vehicle.bodyParts` maddesi), "Cevap tipleri" (`ListingDetail.vehicle.bodyParts`) ve "Enum değerleri" (`BodyPart`, `BodyPartCondition`).

Özet:

```ts
type BodyPart =
  | 'FRONT_BUMPER' | 'HOOD' | 'ROOF' | 'TRUNK_LID' | 'REAR_BUMPER'
  | 'LEFT_FRONT_FENDER' | 'LEFT_FRONT_DOOR' | 'LEFT_REAR_DOOR' | 'LEFT_REAR_FENDER'
  | 'RIGHT_FRONT_FENDER' | 'RIGHT_FRONT_DOOR' | 'RIGHT_REAR_DOOR' | 'RIGHT_REAR_FENDER';
type BodyPartCondition = 'ORIGINAL' | 'LOCALLY_PAINTED' | 'PAINTED' | 'REPLACED';

// İstek: vehicle.bodyParts?: Record<BodyPart, BodyPartCondition> | null
// Cevap: vehicle.bodyParts: Record<BodyPart, BodyPartCondition> | null
```

- `null` / alan yok = "satıcı belirtmedi". Doluysa 13 parçanın **hepsi** olmalı; eksik parça ya da `null` değer → `400` (`errors['vehicle.bodyParts']`).
- PUT tam güncellemedir: düzenleme formunda alan gönderilmezse kayıtlı bilgi **silinir**. Formu açarken detaydaki değeri forma yükle.
- Bu bilginin değişmesi ilanı tekrar onaya **göndermez**. Görev 10'daki `needsReapproval` yardımcısını değiştirme.
- Liste uçları bu alanı döndürmez; sadece ilan detayı ve satılmış araç detayı döndürür.

## Adım 0: Ön kontrol

- `git status` temiz değilse **dur ve bana bildir**.
- `npm run lint`, `npm run build`, `npm test` çalıştır; başlangıç durumunu not et.
- Tipler OpenAPI'den üretiliyorsa backend çalışırken (`http://localhost:8080/v3/api-docs`) yeniden üret; elle yazılıyorsa iki enum'u ve alanı tiplere ekle.

## Adım 1: Sabitler (tek yer)

`src/features/listings/bodyParts.ts` (ya da projedeki ilan sabitlerinin durduğu yer):
- Parça sırası (yukarıdaki enum sırası) ve Türkçe adları: Ön tampon, Motor kaputu, Tavan, Bagaj kapağı, Arka tampon, Sol ön çamurluk, Sol ön kapı, Sol arka kapı, Sol arka çamurluk, Sağ ön çamurluk, Sağ ön kapı, Sağ arka kapı, Sağ arka çamurluk.
- Durum etiketleri ve renkleri: Orijinal (gri/nötr), Lokal boyalı (sarı/turuncu), Boyalı (mavi), Değişmiş (kırmızı). Renkler projedeki tasarım token'larından gelsin. Renk körlüğü için her durumda **renge ek olarak** bir ayırt edici de olsun (ör. desen ya da parça üzerinde kısa harf: L / B / D).
- "Hepsi orijinal" başlangıç değerini üreten saf yardımcı.

## Adım 2: Kuş bakışı araç bileşeni

`src/features/listings/components/BodyPartsDiagram.tsx`:
- Elle yazılmış **inline SVG**: üstten bakışta bir sedan silüeti, 13 parça ayrı `<path>` olsun ve her biri `data-part="HOOD"` gibi parça adını taşısın. Ön taraf yukarıda. Sol/sağ, sürücünün yönüne göre (aracın solu çizimin solunda).
- Prop'lar: `value: Record<BodyPart, BodyPartCondition>`, opsiyonel `onPartClick?: (part: BodyPart) => void`.
- `onPartClick` verilmişse (form modu) her parça klavyeyle odaklanabilir ve seçilebilir olsun: `role="button"`, `tabIndex={0}`, Enter/Space, `aria-label="Motor kaputu: Boyalı"`. Verilmemişse (görüntüleme modu) parçalar etkileşimsizdir.
- Altında lejant (dört durum, renk + etiket).
- Dış görsel ya da kütüphane yok. Bileşen 150 satırı geçerse SVG path verisini ayrı bir dosyaya al.

## Adım 3: İlan formu

`ListingForm`'a "Boya / değişen" bölümü:
- Önce bir seçim: "Belirtmek istemiyorum" (varsayılan) / "Parça durumlarını gir".
- İkincisi seçilince şema "hepsi orijinal" ile dolar ve görünür. Kullanıcı bir parçaya tıklayınca durum sırayla döner (Orijinal → Lokal boyalı → Boyalı → Değişmiş → Orijinal). Şemanın yanında ya da altında, aynı 13 parçanın erişilebilir bir listesi olsun: her satırda parça adı + `<select>`. Liste ile şema aynı form state'ini kullanır.
- "Belirtmek istemiyorum"a dönülünce `bodyParts` `null` olur.
- Zod şeması: `bodyParts` ya `null` ya da 13 anahtarın hepsi tanımlı bir kayıt.
- Düzenleme sayfasında detaydaki `vehicle.bodyParts` forma yüklenir (`null` ise "Belirtmek istemiyorum" seçili).
- Backend `errors['vehicle.bodyParts']` dönerse mesaj bu bölümün altında görünür.

## Adım 4: İlan detayı ve satılmış araç detayı

- `vehicle.bodyParts` doluysa: "Boya / Değişen" başlığı altında `BodyPartsDiagram` (görüntüleme modu) ve yanında özet: "2 boyalı, 1 lokal boyalı, 1 değişen" ya da "Tüm parçalar orijinal". Boyalı/değişen parçaların adları listelensin.
- `null` ise: "Satıcı boya / değişen bilgisi girmedi." metni (şema yok).
- Aynı bileşen satılmış araç detay sayfasında da kullanılır.

## Adım 5: Testler

Vitest + React Testing Library + MSW. Kullanıcı davranışını test et. En az şunlar:

1. Detayda dolu `bodyParts`: boyalı parçanın `aria-label`'ı doğru, özet metni doğru; `null`'da "Satıcı ... girmedi" metni görünür, şema görünmez.
2. Formda "Parça durumlarını gir" seçilip kaputa iki kez tıklanınca (ya da select'ten "Boyalı" seçilince) gönderilen istekte `vehicle.bodyParts.HOOD === 'PAINTED'` olur ve 13 anahtarın hepsi vardır.
3. "Belirtmek istemiyorum" ile gönderilen istekte `bodyParts` `null` (ya da yok) olur.
4. Düzenleme formu detaydaki `bodyParts`'ı yükler ve PUT'ta aynen geri gönderir.
5. Parçalar klavyeyle (Tab + Enter) değiştirilebilir.
6. Mevcut ilan formu testleri hâlâ geçer.

Testi geçirmek için testi zayıflatma. Hata koddaysa kodu düzelt.

## Adım 6: Uçtan uca kontrol (backend çalışıyorsa)

Backend `http://localhost:8080`'de ve SeaweedFS açıksa `npm run dev` ile:

1. Yeni ilan ver: kaput lokal boyalı, sol ön kapı boyalı, bagaj kapağı değişmiş. Admin onaylasın. Detayda şema doğru renklerde.
2. İlanı düzenle, sadece tavanı "Değişmiş" yap, kaydet: ilan **yayında kalır** (tekrar onaya düşmez), şema güncellenir.
3. Tekrar düzenle, "Belirtmek istemiyorum" seç, kaydet: detayda "Satıcı ... girmedi" görünür.

Oluşturduğun kullanıcıları ve ilanları raporda listele. Backend çalışmıyorsa bu adımı atla ve raporda belirt. Backend'i kendin başlatmaya çalışma.

## Çalışma sınırları (kesin)

- Sadece bu frontend projesinin klasörüne yaz. Backend klasörüne (`satmis-backend`) **hiçbir şey yazma**.
- `git commit` ve `git push` yapma.
- Var olan dosyaları sormadan silme. Yeni bağımlılık ekleme.

## Adım 7: Son kontrol ve rapor

1. `npm run lint`, `npm run build`, `npm test` çalıştır, sonuçları yaz.
2. Gözden geçir: `any`, kullanılmayan kod, `dangerouslySetInnerHTML`, `div onClick`, 150 satırı aşan bileşenler, dağınık metin/renk sabitleri. Bulduklarını düzelt.
3. Kısa bir rapor yaz:
   - Eklenen/değişen dosyalar
   - Bu belgeden sapmalar ve nedenleri
   - Backend sözleşmesiyle uyuşmayan veya eksik bulduğun her şey (uç, beklenen, gelen)
   - Uçtan uca kontrolün sonucu ya da neden yapılamadığı
