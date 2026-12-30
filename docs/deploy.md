# Sunucuya kurulum

Sunucuda üç container çalışır (`deploy/docker-compose.yml`):

| Servis | Görevi | Dışarı açık mı |
|---|---|---|
| `caddy` | HTTPS sertifikası, web sitesi (React dosyaları), `/api` isteklerini uygulamaya iletme | 80 ve 443 |
| `app` | Backend | Hayır |
| `postgres` | Veritabanı | Hayır, internete çıkışı da yok |

Görseller Cloudflare R2'de durur, mailler SMTP sağlayıcısından (Brevo) gider. SeaweedFS ve Mailpit sadece lokal geliştirme içindir.

Aşağıda `ornek.com` yerine kendi alan adınızı yazın.

## 1. Cloudflare R2

Kodda değişiklik gerekmez, sadece ayar gerekir. Alan adı olmadan 1. ve 2. adım yapılabilir, 3–5 alan adını bekler.

1. **Bucket:** R2 → Create bucket. Ad: `satmis-images`. Yer: otomatik ya da Avrupa. "Jurisdiction" seçerseniz uç adresi değişir (`https://<hesap-id>.eu.r2.cloudflarestorage.com`).
2. **Anahtar:** R2 → API Tokens → Manage → Create Account API token. İzin **Object Read & Write**, "Apply to specific buckets only" ile sadece `satmis-images`. Çıkan *Access Key ID* ve *Secret Access Key* bir kez gösterilir; parola yöneticisine kaydedin, repoya ya da sohbete yazmayın. "Token value" kullanılmaz.
3. **Herkese açık adres:** bucket → Settings → Custom Domains → Add → `img.ornek.com`. Alan adı aynı Cloudflare hesabında olmalıdır. `r2.dev` adresini açmayın: hız sınırı vardır, sadece deneme içindir.
4. **CORS:** bucket → Settings → CORS Policy → JSON. Tarayıcı fotoğrafı doğrudan R2'ye yüklediği için şarttır. `AllowedHeaders`'taki üç başlık da gerekir; adresin sonunda `/` olmaz.
   ```json
   [
     {
       "AllowedOrigins": ["https://ornek.com"],
       "AllowedMethods": ["PUT"],
       "AllowedHeaders": ["content-type", "cache-control", "content-disposition"],
       "MaxAgeSeconds": 3600
     }
   ]
   ```
5. **Önbellek süresi:** alan adı → Caching → Cache Rules. Hostname `img.ornek.com` için Edge TTL'yi "Ignore cache-control header" ile planın izin verdiği en kısa süreye ayarlayın. Görseller 1 yıllık önbellek başlığı taşır; bu kural olmadan silinen bir fotoğraf R2'den kalksa da Cloudflare önbelleğinden uzun süre açılabilir. Acil durumda Caching → Purge ile adres hemen temizlenir. Kural ziyaretçinin kendi tarayıcı önbelleğini etkilemez.

| Ortam değişkeni | Değer |
|---|---|
| `STORAGE_ENDPOINT` | `https://<hesap-id>.r2.cloudflarestorage.com` (sonunda bucket adı ve `/` yok) |
| `STORAGE_BUCKET` | `satmis-images` |
| `STORAGE_ACCESS_KEY` | Access Key ID |
| `STORAGE_SECRET_KEY` | Secret Access Key |
| `STORAGE_PUBLIC_BASE_URL` | `https://img.ornek.com` (sonunda `/` yok) |

## 2. DNS

`ornek.com` ve `www.ornek.com` için sunucunun IPv4 adresine **A** kaydı ekleyin, bulut **gri** ("DNS only") olsun. İkisi de ziyaretçi IP'sinin doğru görünmesi için:

- **Turuncu bulut** açılırsa Caddy herkesi Cloudflare'ın IP'siyle görür ve giriş sınırı yine paylaşılır. Açmak isterseniz önce `Caddyfile`'da `trusted_proxies` ayarlanmalıdır.
- **AAAA (IPv6) kaydı eklemeyin:** Compose ağı IPv4'tür, IPv6 ziyaretçileri tek bir iç adres gibi görünebilir.

`img.ornek.com` kaydını R2 kendisi ekler, o turuncu kalır.

## 3. Sunucu

Docker (Compose eklentisiyle) kurulu, güvenlik duvarında sadece 22, 80 ve 443 açık olmalı.

```bash
git clone https://github.com/FeridunSrky/satmis-backend.git
cd satmis-backend/deploy
cp .env.example .env && chmod 600 .env   # sonra değerleri doldurun
docker compose up -d --build
docker compose ps                        # app "healthy" olmalı
docker compose logs -f app
```

Eksik değişken varsa uygulama açılmaz ve logda adını yazar. Admin olmak için siteye kayıt olun, `APP_ADMIN_EMAILS`'e e-postanızı yazıp `docker compose up -d app` çalıştırın.

**Güncelleme:** `git pull && docker compose build --pull && docker compose up -d`. Site birkaç saniye kesilir. Frontend de bu sırada GitHub'daki `main`'den yeniden derlenir.

**Dikkat:** `docker compose down -v` veritabanını siler. Durdurmak için `-v` olmadan kullanın.

## Güvenlik şartları

Giriş, kayıt ve SMS sınırları ziyaretçinin IP'sine göre sayılır. Uygulama IP'yi Caddy'nin gönderdiği `X-Forwarded-For` başlığından alır (`server.forward-headers-strategy=native`). İki şart bozulursa sınırlar işe yaramaz:

1. **8080 dışarı açılmaz.** `app` servisine `ports` eklemeyin. Uygulama bu başlığa iç ağdan gelen her istekte güvenir; Caddy'yi atlayan biri uydurma IP gönderebilir. Geçici olarak gerekirse sadece `127.0.0.1:8080:8080` kullanın.
2. **Caddy'nin önüne başka proxy konursa** `trusted_proxies` ayarlanır (bkz. DNS).

## Telefon doğrulamayı açma

Netgsm hesabı hazır olunca `.env`'de `NETGSM_*` değerlerini doldurup `PHONE_VERIFICATION_ENABLED=true` yapın ve `docker compose up -d app` çalıştırın. O zamana kadar verilmiş ilanlar yayında kalır; satıcılar yeni ilan verirken numarasını doğrular. Açmadan önce `NetgsmSmsSender`'daki istek biçimini Netgsm belgesiyle karşılaştırın.
