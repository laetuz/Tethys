package id.neotica.tethys.di

import id.neotica.tethys.data.AndroidAquariumStore
import id.neotica.tethys.data.AquariumStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidStoreModule = module {
    single<AquariumStore> { AndroidAquariumStore(androidContext()) }
}
