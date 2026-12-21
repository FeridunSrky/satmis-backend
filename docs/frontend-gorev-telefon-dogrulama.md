# satmis.com Frontend Görevi 14: SMS ile Telefon Doğrulama

Proje kökündeki `CLAUDE.md` dosyasını oku ve oradaki kurallara uy. Mevcut e-posta doğrulama akışını (doğrulama bandı, "tekrar gönder", `EMAIL_NOT_VERIFIED` ele alışı), profil sayfasını, kayıt formunu, ilan verme sayfasını ve ilan detayındaki satıcı kartını oku; aynı kalıpları kullan.

Bu belgedeki adımları **sırayla** uygula. Her adımdan sonra `npm run lint` ve `npm run build` çalıştır, hata varsa düzelt, sonra devam et. Bana soru sormadan ilerle. Karar vermen gerekirse bu belgeye en yakın seçeneği seç ve sonda raporla.

**Ön koşul:** Görev 13 (boya / değişen) tamamlanmış olmalı. Tamamlanmamışsa **dur ve bana bildir**.

## Hedef

İlanda yayınlanan telefon numarasının satıcıya ait olduğu SMS koduyla kanıtlanır. E-posta doğrulaması **aynen kalır**. Telefon doğrulaması sadece **ilan vermek ve ilan görseli yüklemek** için gerekir. İlan detayında doğrulanmış satıcıya "Telefon doğrulandı" rozeti görünür.

Sözleşme: backend reposundaki `docs/frontend-api.md`:
- "Telefon numarası ve satıcı iletişimi"
- "Telefon doğrulama (SMS)"
- "İstek sınırı (429)"
- Genel kurallardaki `code` listesi

Özet:

```ts
// UserResponse'a eklendi
phoneVerified: boolean;
// ListingDetail.seller'a eklendi (anonimde de gelir)
phoneVerified: boolean;

// POST /api/users/me/phone-verification          → 204 | 409 | 422 PHONE_REQUIRED | 429 (+Retry-After) | 503
// POST /api/users/me/phone-verification/confirm  { code: "482913" }
//                                                 → 204 | 400 | 409 | 422 PHONE_CODE_INVALID | 422 PHONE_CODE_EXPIRED
// POST /api/listings, POST /api/listing-images    → 422 PHONE_NOT_VERIFIED
```

Önemli kurallar:
- Telefon artık **sadece Türkiye cep numarası**: `^(\+90|90|0)?5[0-9]{9}$`. Backend boşluk ve tire kabul etmez; formda kullanıcı "0532 123 45 67" yazabilir, ama göndermeden önce rakam ve `+` dışındaki karakterleri temizle. Backend numarayı `+905XXXXXXXXX` olarak saklar ve öyle döndürür.
- Profilde numara değişirse `phoneVerified` `false` döner. Mevcut tüm kullanıcılar `false` ile başlar.
- Kod 3 dakika geçerli; kodlar arasında 60 sn bekleme var; kullanıcı başına 24 saatte 5 SMS gönderilebilir. `429` gelirse `Retry-After` (saniye) ile geri sayım göster.
- `503`: SMS gönderilemedi. Bekleme süresi başlamadığı için hemen tekrar denenebilir.

## Adım 0: Ön kontrol

- `git status` temiz değilse **dur ve bana bildir**.
- `npm run lint`, `npm run build`, `npm test` çalıştır; başlangıç durumunu not et.
- Tipleri güncelle: OpenAPI'den üretiliyorsa backend çalışırken yeniden üret, elle yazılıyorsa elle ekle. Ardından hata kodu tipine `PHONE_NOT_VERIFIED`, `PHONE_CODE_INVALID`, `PHONE_CODE_EXPIRED` değerlerini ekle.

## Adım 1: Telefon alanı (kayıt ve profil)

- Zod şeması: girdi önce temizlenir (rakam ve `+` kalır), sonra yukarıdaki desenle doğrulanır. Hata mesajı: "Geçerli bir cep telefonu numarası girin (örn. 05321234567)".
- Yer tutucu: `05XX XXX XX XX`.
- Kayıt ve profil aynı şemayı kullansın (tek yerde dursun).
- Profil formunda numara değiştirilip kaydedilirse ve cevapta `phoneVerified: false` gelirse şu bilgiyi göster: "Numaranız değişti, ilan verebilmek için yeni numaranızı doğrulayın".

## Adım 2: API ve hook'lar

`src/features/account` (ya da e-posta doğrulamasının durduğu feature) altında:
- `sendPhoneCode()` ve `confirmPhoneCode(code)` API fonksiyonları (mevcut API katmanı üzerinden).
- TanStack Query mutation hook'ları. Başarılı `confirm`'dan sonra mevcut kullanıcı sorgusunu invalidate et.
- `429` cevabındaki `Retry-After` header'ını okuyan saf bir yardımcı yaz. Header yoksa 60 sn varsay.

## Adım 3: Doğrulama bileşeni

`PhoneVerificationDialog` (ya da projedeki diyalog kalıbına uyan bir panel):
1. Profildeki numarayı maskeli göster ("+90 532 *** ** 67") ve "Kod gönder" butonu.
2. Kod gönderilince: 6 haneli kod alanı (`inputMode="numeric"`, `autoComplete="one-time-code"`, `maxLength=6`, sadece rakam), "Doğrula" butonu, 3 dakikalık geçerlilik sayacı ve "Tekrar gönder" butonu. "Tekrar gönder" 60 sn sayaç dolana kadar pasif olsun.
3. Hatalar:
   - `PHONE_CODE_INVALID`: mesajı alanın altında göster ("Kod hatalı, 4 deneme hakkınız kaldı"), alanı temizle, odakla.
   - `PHONE_CODE_EXPIRED`: mesajı göster, kod alanını kapat, "Yeni kod iste"yi öne çıkar.
   - `429`: `Retry-After` kadar geri sayım; mesajı göster.
   - `409` (numara başka hesapta): mesajı göster ve "Numarayı değiştir" bağlantısıyla profile yönlendir.
   - `422 PHONE_REQUIRED`: "Profilinize geçerli bir cep numarası girin" ve profile bağlantı.
   - `503`: mesajı göster, buton hemen tekrar kullanılabilir.
4. Başarıda diyalog kapanır, bildirim (toast) gösterilir: "Telefon numaranız doğrulandı".
5. Erişilebilirlik: kod alanının `label`'ı olsun, hata mesajı `aria-describedby` ile bağlansın, sayaç ekran okuyucuyu her saniye rahatsız etmesin (`aria-live` sadece önemli değişimlerde).

## Adım 4: Uyarılar ve yönlendirmeler

- E-posta bandına benzer bir **telefon bandı**: kullanıcı giriş yapmış, `emailVerified === true` ve `phoneVerified === false` ise "İlan verebilmek için telefon numaranızı doğrulayın · Doğrula". Butonu diyaloğu açar. E-posta doğrulanmamışsa önce e-posta bandı görünsün (aynı anda ikisi değil).
- İlan verme sayfası ve görsel yükleme: `422 PHONE_NOT_VERIFIED` gelirse diyaloğu aç. Doğrulama bitince kullanıcı kaldığı yerden devam edebilsin; form verisi kaybolmasın.
- İlan verme sayfasına girişte `phoneVerified === false` ise formun üstünde aynı uyarıyı göster (kullanıcı formu doldurduktan sonra şaşırmasın).
- Profil sayfasında telefonun yanında rozet: "Doğrulandı" ya da "Doğrulanmadı · Doğrula".

## Adım 5: İlan detayı

- Satıcı kartında `seller.phoneVerified === true` ise numaranın yanında "Telefon doğrulandı" rozeti (ikon + metin, sadece renk değil). Anonim kullanıcıda numara gizli olsa da rozet görünür.

## Adım 6: Testler

Vitest + React Testing Library + MSW. Kullanıcı davranışını test et. En az şunlar:

1. Telefon şeması: `0532 123 45 67`, `5321234567`, `+905321234567` geçer; `+4915112345678`, `12ab`, `0212 123 45 67` geçmez; gönderilen değer temizlenmiş olur.
2. Diyalog: "Kod gönder" → kod alanı görünür; "Tekrar gönder" 60 sn pasif. Doğru kod → `confirm` çağrılır, kullanıcı sorgusu yenilenir, toast görünür.
3. `PHONE_CODE_INVALID` mesajı alanın altında görünür; `PHONE_CODE_EXPIRED` "Yeni kod iste"yi öne çıkarır.
4. `429` + `Retry-After: 42` → geri sayım 42'den başlar (sahte zamanlayıcı ile).
5. İlan verme `422 PHONE_NOT_VERIFIED` → diyalog açılır, form verisi korunur.
6. Bant: e-posta doğrulanmamışsa sadece e-posta bandı; e-posta doğrulanmış, telefon doğrulanmamışsa telefon bandı; ikisi de doğrulanmışsa bant yok.
7. İlan detayında `seller.phoneVerified` rozeti anonim kullanıcıda da görünür.
8. Mevcut kayıt/profil/ilan testleri hâlâ geçer (telefon örnek verilerini yeni kurala uydur; testi zayıflatma).

## Adım 7: Uçtan uca kontrol (backend çalışıyorsa)

Backend `http://localhost:8080`'de, Mailpit açıksa (`docker compose up -d mailpit`; SMS'ler `http://localhost:8025`'te `sms@satmis.local` adresine "SMS: +905…" konusuyla düşer) `npm run dev` ile:

1. Yeni kullanıcı kaydol (numarayı `0532 xxx xx xx` biçiminde yaz), e-postayı doğrula → telefon bandı görünür.
2. İlan vermeyi dene → doğrulama diyaloğu açılır. Kod gönder → Mailpit'te kodu bul → önce yanlış kod gir (kalan hak mesajı), sonra doğru kod → bant kalkar, ilan gönderilir.
3. Hemen "Tekrar gönder" butonuna bakarak 60 sn beklemeyi gör (pasif olmalı).
4. Profilde numarayı değiştir → "Doğrulanmadı" rozeti ve bant geri gelir.
5. İlan detayında (çıkış yapmış halde de) "Telefon doğrulandı" rozetini gör.

Oluşturduğun kullanıcıları ve ilanları raporda listele. Backend çalışmıyorsa bu adımı atla ve raporda belirt. Backend'i kendin başlatmaya çalışma.

## Çalışma sınırları (kesin)

- Sadece bu frontend projesinin klasörüne yaz. Backend klasörüne (`satmis-backend`) **hiçbir şey yazma**.
- `git commit` ve `git push` yapma.
- Var olan dosyaları sormadan silme. Yeni bağımlılık ekleme.

## Adım 8: Son kontrol ve rapor

1. `npm run lint`, `npm run build`, `npm test` çalıştır, sonuçları yaz.
2. Gözden geçir: `any`, kullanılmayan kod, `dangerouslySetInnerHTML`, `div onClick`, 150 satırı aşan bileşenler, kopyalanmış bant/diyalog kodu, dağınık metinler. Bulduklarını düzelt.
3. Kısa bir rapor yaz:
   - Eklenen/değişen dosyalar
   - Bu belgeden sapmalar ve nedenleri
   - Backend sözleşmesiyle uyuşmayan veya eksik bulduğun her şey (uç, beklenen, gelen)
   - Uçtan uca kontrolün sonucu ya da neden yapılamadığı
