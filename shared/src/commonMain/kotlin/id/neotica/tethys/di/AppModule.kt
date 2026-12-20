package id.neotica.tethys.di

import id.neotica.tethys.feature.tethys.TethysViewModel
import org.koin.dsl.module

val appModule = module {
    single { TethysViewModel(store = get()) }
}
