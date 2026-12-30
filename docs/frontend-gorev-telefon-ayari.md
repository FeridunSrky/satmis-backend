# Frontend görevi: Telefon doğrulama kapalıyken arayüz

Sözleşme: `frontend-api.md` → **"Telefon doğrulama (SMS)"**. SMS hesabı açılana kadar canlıda telefon doğrulama kapalıdır; frontend bunu `UserResponse.phoneVerificationEnabled` alanından öğrenir.

## Yapılacaklar

1. `UserResponse` tipine `phoneVerificationEnabled: boolean` eklenir.
2. `needsPhoneVerification` sadece `phoneVerificationEnabled` `true` iken `true` dönebilir (bant ve uyarı buna bağlı).
3. `false` iken doğrulama penceresi açılmaz, profildeki telefon doğrulama bölümü görünmez. Telefon alanı ve zorunluluğu değişmez.
4. "Telefon doğrulandı" rozeti olduğu gibi kalır (`phoneVerified` / `seller.phoneVerified`).

## Testler

- `false`: e-postası doğrulanmış, telefonu doğrulanmamış kullanıcı bant ve uyarı görmez, ilan formunu gönderebilir.
- `true`: mevcut davranış değişmez.
