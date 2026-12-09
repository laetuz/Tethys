package id.neotica.tethys.di

import id.neotica.tethys.data.AquariumStore
import id.neotica.tethys.data.DesktopAquariumStore
import org.koin.dsl.module

val desktopStoreModule = module {
    single<AquariumStore> { DesktopAquariumStore() }
}
