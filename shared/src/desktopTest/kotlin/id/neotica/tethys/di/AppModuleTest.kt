package id.neotica.tethys.di

import id.neotica.tethys.data.AquariumProgress
import id.neotica.tethys.data.AquariumStore
import id.neotica.tethys.feature.tethys.TethysViewModel
import kotlin.test.Test
import kotlin.test.assertNotNull
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class AppModuleTest {
    private class FakeStore : AquariumStore {
        override fun load(): AquariumProgress = AquariumProgress()
        override fun save(progress: AquariumProgress) = Unit
    }

    @Test
    fun resolvesViewModelWithOnlyStore() {
        val app = koinApplication {
            modules(
                appModule,
                module { single<AquariumStore> { FakeStore() } }
            )
        }
        try {
            assertNotNull(app.koin.get<TethysViewModel>())
        } finally {
            app.close()
        }
    }
}
