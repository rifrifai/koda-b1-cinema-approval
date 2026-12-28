# koda-b1-cinema-approval

Mini Task 1 (Cinema Approval) – pengajuan perpanjangan waktu booking.
Melanjutkan `koda-b1-cinema-events` (RBAC, reservasi kursi, event, notifikasi).

- Java 25, Maven (`modelVersion` 4.0.0), Spring Boot 4.0.0

## Fitur

`POST /api/bookings/{id}/extension-requests` body `{ "additionalMinutes": 15, "reason": "..." }` (CUSTOMER)

| Aturan | Hasil bila dilanggar |
|--------|----------------------|
| Booking milik pemanggil | 403 |
| Booking berstatus `PENDING_PAYMENT` | 409 |
| Masa berlaku booking belum habis (`expires_at > sekarang`) | 409 |
| `additionalMinutes` ≤ `booking.extension.max-minutes` (default 30) | 422 |
| Belum ada pengajuan untuk booking tersebut | pengajuan kedua → **409 Conflict** |

Pengajuan disimpan sebagai `PENDING` pada tabel `booking_extensions` (FK `booking_id` → `bookings`,
migration V9). Proses ini hanya `INSERT`: `bookings.expires_at`, status booking, dan status kursi tidak diubah.
Persetujuan/penolakan (`APPROVED`/`REJECTED`) adalah langkah terpisah yang belum diminta pada tugas ini.

Keunikan dijaga dua lapis: pengecekan `existsByBookingId` di service dan `UNIQUE (booking_id)` di database
(dengan `saveAndFlush`, request bersamaan yang lolos pengecekan tetap berakhir 409 lewat handler
`DataIntegrityViolationException`).

`GET /api/bookings/{id}/extension-requests` menampilkan pengajuan milik booking sendiri (404 bila belum ada).

## Pengujian

```bash
mvn test
```

`BookingExtensionServiceTest`: pengajuan tersimpan `PENDING` dengan `bookingExpiresAt` tidak berubah dan tanpa
perubahan pada booking (tidak ada transition/save/expire); pengajuan kedua ditolak; bukan pemilik; status bukan
PENDING_PAYMENT; booking kedaluwarsa; melebihi batas menit; booking tidak ada. Skenario manual: `http/extension.http`.
