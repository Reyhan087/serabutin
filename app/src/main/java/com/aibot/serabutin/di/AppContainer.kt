package com.aibot.serabutin.di

import android.content.Context
import com.aibot.serabutin.data.remote.CloudinaryUploader
import com.aibot.serabutin.data.repository.AdminRepository
import com.aibot.serabutin.data.repository.ApplicationRepository
import com.aibot.serabutin.data.repository.AuthRepository
import com.aibot.serabutin.data.repository.DisputeRepository
import com.aibot.serabutin.data.repository.NotificationRepository
import com.aibot.serabutin.data.repository.OfferRepository
import com.aibot.serabutin.data.repository.ReportRepository
import com.aibot.serabutin.data.repository.ReviewRepository
import com.aibot.serabutin.data.repository.SafeSessionRepository
import com.aibot.serabutin.data.repository.ServiceRepository
import com.aibot.serabutin.data.repository.TaskRepository
import com.aibot.serabutin.data.repository.UserRepository
import com.aibot.serabutin.data.repository.VerificationRepository
import com.aibot.serabutin.data.repository.WalletRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

/**
 * Tempat menyimpan instance repository (pengganti sederhana Hilt).
 * ViewModel mengambil repository dari sini, misalnya AppContainer.authRepository.
 */
object AppContainer {
    private lateinit var appContext: Context

    /** Dipanggil sekali dari SerabutinApp.onCreate(). */
    fun init(context: Context) { appContext = context.applicationContext }

    val cloudinaryUploader by lazy { CloudinaryUploader(appContext) }
    val authRepository by lazy { AuthRepository(Firebase.auth) }
    val userRepository by lazy { UserRepository(Firebase.firestore) }
    val walletRepository by lazy { WalletRepository(Firebase.firestore) }
    val taskRepository by lazy { TaskRepository(Firebase.firestore) }
    val applicationRepository by lazy { ApplicationRepository(Firebase.firestore) }
    val verificationRepository by lazy { VerificationRepository(Firebase.firestore, cloudinaryUploader) }
    val adminRepository by lazy { AdminRepository(Firebase.firestore) }
    val safeSessionRepository by lazy { SafeSessionRepository(Firebase.firestore) }
    val disputeRepository by lazy { DisputeRepository(Firebase.firestore) }
    val notificationRepository by lazy { NotificationRepository(Firebase.firestore) }
    val reviewRepository by lazy { ReviewRepository(Firebase.firestore) }
    val serviceRepository by lazy { ServiceRepository(Firebase.firestore) }
    val reportRepository by lazy { ReportRepository(Firebase.firestore) }
    val offerRepository by lazy { OfferRepository(Firebase.firestore) }
}
