# Frontend görevi: Gizlenen satış kuralları

Sözleşme: `frontend-api.md` → **"Satış"** ve **"Satış kaydını gizleme"**.

## Backend'de değişen

- `DELETE /api/listings/{id}/sale`: `sale.hidden: true` ise artık `422` (mesaj Türkçe, `code` yok).
- Yeni uç: `POST /api/admin/sold-vehicles/{id}/unhide` (admin, gövde yok) → `ListingDetail` (`sale.hidden: false`).
- `GET /api/users/me/listings` satırlarına `saleHidden: boolean` eklendi (`OwnListingSummary`). Diğer liste uçlarında yok.

## Yapılacaklar

1. **Sahip:** satış gizliyken (detayda `sale.hidden`, "İlanlarım" listesinde `saleHidden`) "Tekrar yayına al" butonu görünmez. Gizleme uyarısı kalır ve ilanın bu durumda tekrar yayına alınamayacağını söyler.
2. **Admin ilan incelemesi:** satış gizliyse "Gizlendi" rozetinin yanında "Gizlemeyi kaldır" butonu. Onaydan sonra `unhide` çağrılır; ilan, satılmış araç listesi ve özeti yenilenir. Hatada backend mesajı gösterilir.
3. "Satışı gizle" onay metnindeki "Geri alınamaz." ifadesi kaldırılır.

## Testler

- Gizli satışta sahibine "Tekrar yayına al" görünmez, gizli olmayanda görünür. Gizli satışı tekrar yayına alan mevcut test buna göre değişir.
- Admin "Gizlemeyi kaldır" onaydan sonra `unhide` çağırır ve rozet kalkar; onaydan önce istek gitmez.
