package com.aibot.serabutin.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.tasks.await

/** Satu-satunya tempat yang memanggil Firebase Auth. */
class AuthRepository(private val auth: FirebaseAuth) {

    val currentUid: String? get() = auth.currentUser?.uid
    val currentEmail: String? get() = auth.currentUser?.email

    suspend fun signIn(email: String, password: String): Result<String> = runCatching {
        auth.signInWithEmailAndPassword(email.trim(), password).await().user!!.uid
    }.mapError()

    suspend fun signUp(email: String, password: String): Result<String> = runCatching {
        auth.createUserWithEmailAndPassword(email.trim(), password).await().user!!.uid
    }.mapError()

    fun signOut() = auth.signOut()

    /** Kirim email atur ulang password (tautan dari Firebase). */
    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await()
        Unit
    }.mapError()

    /** Ubah pesan error Firebase jadi bahasa Indonesia yang ramah. */
    private fun <T> Result<T>.mapError(): Result<T> = recoverCatching { e ->
        throw Exception(
            when (e) {
                is FirebaseAuthUserCollisionException -> "Email ini sudah terdaftar. Silakan masuk."
                is FirebaseAuthWeakPasswordException -> "Password terlalu lemah, minimal 6 karakter."
                is FirebaseAuthInvalidUserException -> "Akun tidak ditemukan atau dinonaktifkan."
                is FirebaseAuthInvalidCredentialsException -> "Email atau password salah."
                is FirebaseNetworkException -> "Tidak ada koneksi internet."
                else -> e.message ?: "Terjadi kesalahan."
            }
        )
    }
}
