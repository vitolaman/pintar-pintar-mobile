package com.getmobilestack.kmp.pintar.shopping

/** Learner-facing text for a rejected discount or voucher code; mirrors the web's checkout-code-message.ts. */
fun codeRejectionMessage(reason: String): String = when (reason) {
    "not_found" -> "Kode voucher tidak ditemukan."
    "expired" -> "Voucher sudah kedaluwarsa atau tidak aktif."
    "not_started" -> "Voucher belum mulai berlaku."
    "used_up" -> "Kuota voucher sudah habis."
    "already_used" -> "Voucher ini sudah pernah kamu gunakan."
    "minimum_not_met" -> "Minimum transaksi voucher belum terpenuhi."
    "not_applicable" -> "Voucher tidak berlaku untuk produk yang dipilih."
    else -> "Voucher tidak dapat digunakan."
}
