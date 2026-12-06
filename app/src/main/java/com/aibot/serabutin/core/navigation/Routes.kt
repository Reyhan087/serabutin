package com.aibot.serabutin.core.navigation

/** Nama rute layar. */
object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val COMPLETE_PROFILE = "complete_profile"
    const val MAIN = "main"            // berisi bottom bar

    // Tab di bottom bar
    const val HOME = "home"            // S-06 Beranda Tugas
    const val BROWSE = "browse"        // Cari tugas
    const val MY_TASKS = "my_tasks"    // Aktivitas (S-09 Tugas Saya)
    const val WALLET = "wallet"        // S-14 Dompet
    const val CREATE = "create"        // tombol +: pilih Pasang tugas / Tawarkan jasa

    const val MY_LIST = "my_list/{section}?filter={filter}"   // daftar satu bagian Aktivitas
    fun myList(section: String, filter: Int = 0) = "my_list/$section?filter=$filter"

    const val PROFILE = "profile"      // layar penuh, dibuka dari tombol profil di Beranda

    const val TASK_DETAIL = "task/{taskId}"   // S-07
    const val POST_TASK = "post_task"         // S-16 (navigasi biasa)
    const val POST_TASK_PATTERN = "post_task?serviceId={serviceId}&pkg={pkg}&offerId={offerId}" // + dari "Pesan jasa" (pkg = indeks paket)
    fun orderService(serviceId: String, pkg: Int = 0) = "post_task?serviceId=$serviceId&pkg=$pkg"
    /** Pesan dengan harga final dari penawaran custom yang disetujui. */
    fun orderOffer(serviceId: String, offerId: String) = "post_task?serviceId=$serviceId&offerId=$offerId"
    const val OFFER_REQUEST = "offer_request/{serviceId}"
    fun offerRequest(serviceId: String) = "offer_request/$serviceId"
    const val OFFER_DETAIL = "offer/{offerId}"
    fun offerDetail(id: String) = "offer/$id"

    // Jasa
    const val SERVICE_DETAIL = "service/{serviceId}"
    fun serviceDetail(id: String) = "service/$id"
    const val SERVICE_FORM = "service_form?serviceId={serviceId}"
    fun serviceForm(id: String? = null) = if (id == null) "service_form" else "service_form?serviceId=$id"
    const val SERVICES_HUB = "services_hub?tab={tab}"   // Jasa: Pesanan | Penawaran | Jasa saya
    fun servicesHub(tab: Int) = "services_hub?tab=$tab"

    /** Nilai khusus untuk membuka tab Cari langsung di segmen Jasa. */
    const val BROWSE_SERVICES = "browse_services"
    const val APPLICANTS = "applicants/{taskId}" // S-17
    const val PROGRESS = "progress/{taskId}"     // S-10 Pengerjaan + S-18 Tinjau Hasil
    const val SUBMIT_PROOF = "proof/{taskId}"    // S-12

    fun progress(taskId: String) = "progress/$taskId"
    fun safeMode(taskId: String) = "safe_mode/$taskId"
    fun submitProof(taskId: String) = "proof/$taskId"

    fun taskDetail(taskId: String) = "task/$taskId"
    fun applicants(taskId: String) = "applicants/$taskId"
    const val SAFE_MODE = "safe_mode/{taskId}" // S-11
    const val ADMIN_HOME = "admin"            // S-21, S-22
    const val VERIFICATION = "verification"   // S-20
    const val NOTIFICATIONS = "notifications"
    const val EDIT_PROFILE = "edit_profile"
}
