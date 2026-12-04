package ir.partshops.nativeapp

import android.app.Application
import android.content.Context
import ir.partshops.nativeapp.data.local.PersistentCookieJar
import ir.partshops.nativeapp.data.remote.ApiClient
import ir.partshops.nativeapp.data.repository.AuthRepository
import ir.partshops.nativeapp.data.repository.PartshopRepository

class AppContainer(context: Context) {
    private val cookieJar = PersistentCookieJar(context)
    private val api = ApiClient.create(cookieJar)

    val authRepository = AuthRepository(api, cookieJar)
    val repository = PartshopRepository(api)
}

class PartshopApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
