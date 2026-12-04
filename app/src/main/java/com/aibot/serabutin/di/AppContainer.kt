package com.aibot.serabutin.di

import com.aibot.serabutin.data.repository.ApplicationRepository
import com.aibot.serabutin.data.repository.AuthRepository
import com.aibot.serabutin.data.repository.TaskRepository
import com.aibot.serabutin.data.repository.UserRepository
import com.aibot.serabutin.data.repository.WalletRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

/**
 * Tempat menyimpan instance repository (pengganti sederhana Hilt).
 * ViewModel mengambil repository dari sini, misalnya AppContainer.authRepository.
 */
object AppContainer {
    val authRepository by lazy { AuthRepository(Firebase.auth) }
    val userRepository by lazy { UserRepository(Firebase.firestore) }
    val walletRepository by lazy { WalletRepository(Firebase.firestore) }
    val taskRepository by lazy { TaskRepository(Firebase.firestore) }
    val applicationRepository by lazy { ApplicationRepository(Firebase.firestore) }
}
